package com.chefsystem.controller;

import com.chefsystem.dto.PasswordResetDTO;
import com.chefsystem.dto.PasswordResetRequestDTO;
import com.chefsystem.entity.AuditLog;
import com.chefsystem.entity.Otp;
import com.chefsystem.admin.entity.User;
import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.service.AuditLogService;
import com.chefsystem.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

@Controller
@RequestMapping("/password-reset")
@RequiredArgsConstructor
public class CustomerPasswordResetController {

    private final OtpService otpService;
    private final UserRepository userRepository;
    private final com.chefsystem.repository.CustomerRepository customerRepository; // Added
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    /**
     * Show password reset request form
     */
    @GetMapping("/request")
    public String showResetRequestForm(Model model) {
        model.addAttribute("requestDTO", new PasswordResetRequestDTO());
        return "customer/security/password-reset-request";
    }

    /**
     * Process password reset request and send OTP
     */
    @PostMapping("/request")
    public String processResetRequest(@Valid @ModelAttribute PasswordResetRequestDTO requestDTO,
            BindingResult result,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", "Invalid email format");
            return "redirect:/password-reset/request";
        }

        try {
            // Sync User if needed
            if (userRepository.findByEmail(requestDTO.getEmail()).isEmpty()) {
                com.chefsystem.entity.Customer customer = customerRepository.findByEmail(requestDTO.getEmail())
                        .orElse(null);
                if (customer != null) {
                    User newUser = new User();
                    newUser.setEmail(customer.getEmail());
                    newUser.setPassword(customer.getPasswordHash());
                    newUser.setFullName(customer.getFullName());
                    newUser.setRole(com.chefsystem.admin.entity.User.Role.CUSTOMER);
                    newUser.setEnabled(true);
                    newUser.setStatus(com.chefsystem.admin.entity.AccountStatus.ACTIVE);
                    newUser.setCreatedAt(customer.getCreatedAt()); // Preserve date if possible
                    userRepository.save(newUser);
                }
            }

            // Generate and send OTP
            otpService.generatePasswordResetOtp(requestDTO.getEmail());

            // Log event (without user object since not authenticated)
            User user = userRepository.findByEmail(requestDTO.getEmail()).orElse(null);
            if (user != null) {
                auditLogService.logSecurity(
                        user,
                        "PASSWORD_RESET_REQUESTED",
                        AuditLog.EventStatus.SUCCESS,
                        "Password reset OTP sent to email",
                        request);
            }

            redirectAttributes.addFlashAttribute("success",
                    "If an account exists with this email, you will receive an OTP shortly.");
            // redirectAttributes.addFlashAttribute("email", requestDTO.getEmail()); // Use
            // URL param instead

            return "redirect:/password-reset/verify?email=" + requestDTO.getEmail();

        } catch (Exception e) {
            String errorMsg = e.getMessage();
            if (errorMsg != null && errorMsg.contains("Failed to send OTP email")) {
                // Smtp failure. We can't proceed easily unless we show the OTP, but we don't
                // have it.
                // Just show message.
                errorMsg = "Email sending failed. Please check SMTP configuration.";
            }

            redirectAttributes.addFlashAttribute("error", userIsMissing(e) ? "User not found" : errorMsg);
            return "redirect:/password-reset/request";
        }
    }

    private boolean userIsMissing(Exception e) {
        return e.getMessage() != null && e.getMessage().contains("User not found");
    }

    /**
     * Show OTP verification and password reset form
     */
    @GetMapping("/verify")
    public String showResetForm(@RequestParam(required = false) String email, Model model) {
        model.addAttribute("resetDTO", new PasswordResetDTO());
        model.addAttribute("email", email);
        return "customer/security/password-reset";
    }

    /**
     * Process password reset with OTP verification
     */
    @PostMapping("/verify")
    public String processPasswordReset(@RequestParam String email,
            @Valid @ModelAttribute PasswordResetDTO resetDTO,
            BindingResult result,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", result.getAllErrors().get(0).getDefaultMessage());
            redirectAttributes.addFlashAttribute("email", email);
            return "redirect:/password-reset/verify";
        }

        // Validate password match
        if (!resetDTO.getNewPassword().equals(resetDTO.getConfirmPassword())) {
            redirectAttributes.addFlashAttribute("error", "Passwords do not match");
            redirectAttributes.addFlashAttribute("email", email);
            return "redirect:/password-reset/verify";
        }

        try {
            // Validate OTP
            if (!otpService.validateOtp(email, resetDTO.getOtpCode(), Otp.OtpPurpose.PASSWORD_RESET)) {
                User user = userRepository.findByEmail(email).orElse(null);
                if (user != null) {
                    auditLogService.logSecurity(
                            user,
                            "PASSWORD_RESET_FAILED",
                            AuditLog.EventStatus.FAILURE,
                            "Invalid or expired OTP",
                            request);
                }

                redirectAttributes.addFlashAttribute("error", "Invalid or expired OTP");
                redirectAttributes.addFlashAttribute("email", email);
                return "redirect:/password-reset/verify";
            }

            // Get user
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Update password
            user.setPassword(passwordEncoder.encode(resetDTO.getNewPassword()));
            user.setLastPasswordChange(LocalDateTime.now());
            user.setFailedLoginAttempts(0);
            user.setAccountLocked(false);
            userRepository.save(user);

            // Mark OTP as used
            otpService.markOtpAsUsed(email, resetDTO.getOtpCode(), Otp.OtpPurpose.PASSWORD_RESET);

            // Log success
            auditLogService.logSecurity(
                    user,
                    "PASSWORD_RESET_SUCCESS",
                    AuditLog.EventStatus.SUCCESS,
                    "Password reset successfully",
                    request);

            redirectAttributes.addFlashAttribute("success",
                    "Password reset successfully! You can now login with your new password.");

            return "redirect:/login";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            redirectAttributes.addFlashAttribute("email", email);
            return "redirect:/password-reset/verify";
        }
    }
}
