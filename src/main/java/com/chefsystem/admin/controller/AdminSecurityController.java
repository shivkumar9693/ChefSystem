package com.chefsystem.admin.controller;

import com.chefsystem.entity.AdminUser;
import com.chefsystem.repository.AdminUserRepository;
import com.chefsystem.security.AdminUserDetails;
import com.chefsystem.service.NotificationService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.util.Random;

@Controller
@RequestMapping("/admin/security")
@RequiredArgsConstructor
public class AdminSecurityController {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    @GetMapping
    public String index(Model model, @AuthenticationPrincipal AdminUserDetails userDetails) {
        if (userDetails == null)
            return "redirect:/admin/login";
        model.addAttribute("adminEmail", userDetails.getUsername());
        return "admin/security/index";
    }

    @PostMapping("/update")
    public String updateCredentials(
            @RequestParam String currentPassword,
            @RequestParam(required = false) String newEmail,
            @RequestParam(required = false) String newPassword,
            @RequestParam(required = false) String confirmPassword,
            @AuthenticationPrincipal AdminUserDetails userDetails,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (userDetails == null)
            return "redirect:/admin/login";

        AdminUser admin = adminUserRepository.findById(userDetails.getAdminUser().getId())
                .orElseThrow(() -> new RuntimeException("Admin not found"));

        // Verify current password
        if (!passwordEncoder.matches(currentPassword, admin.getPasswordHash())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Current password is incorrect.");
            return "redirect:/admin/security";
        }

        boolean changeRequested = false;
        String pendingEmail = admin.getEmail(); // Default to current
        String pendingPasswordHash = null;

        // Check Email Change
        if (newEmail != null && !newEmail.isBlank() && !newEmail.equalsIgnoreCase(admin.getEmail())) {
            if (adminUserRepository.existsByEmailIgnoreCase(newEmail)) {
                redirectAttributes.addFlashAttribute("errorMessage", "Email already in use.");
                return "redirect:/admin/security";
            }
            pendingEmail = newEmail;
            changeRequested = true;
        }

        // Check Password Change
        if (newPassword != null && !newPassword.isBlank()) {
            if (!newPassword.equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("errorMessage", "New passwords do not match.");
                return "redirect:/admin/security";
            }
            pendingPasswordHash = passwordEncoder.encode(newPassword);
            changeRequested = true;
        }

        if (!changeRequested) {
            redirectAttributes.addFlashAttribute("infoMessage", "No changes were made.");
            return "redirect:/admin/security";
        }

        // Generate OTP
        String otp = String.format("%06d", new Random().nextInt(999999));

        // Store in Session
        session.setAttribute("SECURITY_OTP", otp);
        session.setAttribute("PENDING_EMAIL", pendingEmail); // This contains the NEW email if changed, or old if not
        session.setAttribute("PENDING_PASSWORD_HASH", pendingPasswordHash); // Null if no pass change
        session.setAttribute("OTP_EXPIRY", Instant.now().plusSeconds(300)); // 5 mins

        // Send Email (send to current email for security)
        String recipient = admin.getEmail();
        notificationService.sendEmail(recipient, "Security Verification Code",
                "Your verification code is: <b>" + otp
                        + "</b>.<br>If you did not request this, please contact support immediately.");

        return "redirect:/admin/security/verify";
    }

    @GetMapping("/verify")
    public String verifyPage() {
        return "admin/security/verify-otp";
    }

    @PostMapping("/verify")
    public String verifyOtp(@RequestParam String otp, HttpSession session,
            @AuthenticationPrincipal AdminUserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        String sessionOtp = (String) session.getAttribute("SECURITY_OTP");
        Instant expiry = (Instant) session.getAttribute("OTP_EXPIRY");

        if (sessionOtp == null || expiry == null || Instant.now().isAfter(expiry)) {
            redirectAttributes.addFlashAttribute("error", "Verification code expired or invalid. Please try again.");
            return "redirect:/admin/security";
        }

        if (!sessionOtp.equals(otp)) {
            // Keep on verify page
            RedirectAttributes verifyAttrs = redirectAttributes; // Just to be explicit
            redirectAttributes.addFlashAttribute("error", "Invalid verification code.");
            return "redirect:/admin/security/verify";
        }

        // Success - Apply Changes
        AdminUser admin = adminUserRepository.findById(userDetails.getAdminUser().getId()).orElseThrow();
        String pendingEmail = (String) session.getAttribute("PENDING_EMAIL");
        String pendingPasswordHash = (String) session.getAttribute("PENDING_PASSWORD_HASH");

        if (pendingEmail != null) {
            admin.setEmail(pendingEmail);
        }
        if (pendingPasswordHash != null) {
            admin.setPasswordHash(pendingPasswordHash);
        }

        admin.setUpdatedAt(Instant.now());
        adminUserRepository.save(admin);

        // Clear session
        session.removeAttribute("SECURITY_OTP");
        session.removeAttribute("PENDING_EMAIL");
        session.removeAttribute("PENDING_PASSWORD_HASH");
        session.removeAttribute("OTP_EXPIRY");

        redirectAttributes.addFlashAttribute("successMessage", "Security credentials updated successfully.");
        return "redirect:/admin/security";
    }
}
