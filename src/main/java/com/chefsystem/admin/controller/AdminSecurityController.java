package com.chefsystem.admin.controller;

import com.chefsystem.entity.AdminUser;
import com.chefsystem.repository.AdminUserRepository;
import com.chefsystem.security.AdminUserDetails;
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

@Controller
@RequestMapping("/admin/security")
@RequiredArgsConstructor
public class AdminSecurityController {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;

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

        boolean changed = false;

        // Update Email if provided and changed
        if (newEmail != null && !newEmail.isBlank() && !newEmail.equalsIgnoreCase(admin.getEmail())) {
            if (adminUserRepository.existsByEmailIgnoreCase(newEmail)) {
                redirectAttributes.addFlashAttribute("errorMessage", "Email already in use.");
                return "redirect:/admin/security";
            }
            admin.setEmail(newEmail);
            changed = true;
        }

        // Update Password if provided
        if (newPassword != null && !newPassword.isBlank()) {
            if (!newPassword.equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("errorMessage", "New passwords do not match.");
                return "redirect:/admin/security";
            }
            admin.setPasswordHash(passwordEncoder.encode(newPassword));
            changed = true;
        }

        if (changed) {
            admin.setUpdatedAt(Instant.now());
            adminUserRepository.save(admin);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Security credentials updated successfully. Please use your new credentials for the next login.");
        } else {
            redirectAttributes.addFlashAttribute("infoMessage", "No changes were made.");
        }

        return "redirect:/admin/security";
    }
}
