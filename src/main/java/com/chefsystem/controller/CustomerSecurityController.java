package com.chefsystem.controller;

import com.chefsystem.dto.TwoFactorSetupDTO;
import com.chefsystem.dto.TwoFactorVerifyDTO;
import com.chefsystem.entity.AuditLog;
import com.chefsystem.admin.entity.User;
import com.chefsystem.security.CustomUserDetails;
import com.chefsystem.service.AuditLogService;
import com.chefsystem.service.TwoFactorAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.security.CustomerUserDetails;
import org.springframework.security.core.Authentication;
import com.chefsystem.admin.entity.User.Role;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/customer/security")
@RequiredArgsConstructor
public class CustomerSecurityController {

    private final TwoFactorAuthService twoFactorAuthService;
    private final AuditLogService auditLogService;
    private final UserRepository userRepository;
    private final com.chefsystem.repository.CustomerRepository customerRepository;
    private final com.chefsystem.service.OtpService otpService;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private User getAuthenticatedUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof CustomUserDetails) {
            return ((CustomUserDetails) principal).getUser();
        } else if (principal instanceof CustomerUserDetails) {
            CustomerUserDetails customerDetails = (CustomerUserDetails) principal;
            String email = customerDetails.getUsername(); // This is email

            // Find or create shadow User
            return userRepository.findByEmail(email).orElseGet(() -> {
                User newUser = new User();
                newUser.setEmail(email);
                newUser.setPassword(customerDetails.getCustomer().getPasswordHash()); // Use same hash or dummy
                newUser.setFullName(customerDetails.getCustomer().getFullName());
                newUser.setRole(Role.CUSTOMER);
                newUser.setEnabled(true);
                newUser.setStatus(com.chefsystem.admin.entity.AccountStatus.ACTIVE);
                newUser.setCreatedAt(LocalDateTime.now());
                newUser.setUpdatedAt(LocalDateTime.now());
                return userRepository.save(newUser);
            });
        }
        return null; // Unknown principal type
    }

    /**
     * Display security settings page
     */
    @GetMapping("/settings")
    public String securitySettings(Authentication authentication, Model model) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        model.addAttribute("user", user);
        model.addAttribute("twoFactorEnabled", twoFactorAuthService.is2FAEnabled(user));

        return "customer/security/security-settings";
    }

    /**
     * Show 2FA setup page
     */
    @GetMapping("/2fa/setup")
    public String show2FASetup(Authentication authentication,
            Model model,
            HttpServletRequest request) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        // Check if already enabled
        if (twoFactorAuthService.is2FAEnabled(user)) {
            return "redirect:/customer/security/settings?error=already_enabled";
        }

        try {
            // Generate setup data
            TwoFactorSetupDTO setupDTO = twoFactorAuthService.generateSetup(user);

            model.addAttribute("setupData", setupDTO);
            model.addAttribute("verifyDTO", new TwoFactorVerifyDTO());
            model.addAttribute("user", user);

            // Log security event
            auditLogService.logSecurity(
                    user,
                    "2FA_SETUP_INITIATED",
                    AuditLog.EventStatus.SUCCESS,
                    "User initiated 2FA setup",
                    request);

            return "customer/security/two-factor-setup";

        } catch (Exception e) {
            return "redirect:/customer/security/settings?error=setup_failed";
        }
    }

    /**
     * Enable 2FA after verification
     */
    @PostMapping("/2fa/enable")
    public String enable2FA(Authentication authentication,
            @Valid @ModelAttribute TwoFactorVerifyDTO verifyDTO,
            BindingResult result,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", "Invalid verification code format");
            return "redirect:/customer/security/2fa/setup";
        }

        try {
            twoFactorAuthService.enable2FA(user, verifyDTO.getCode());

            // Log success
            auditLogService.logSecurity(
                    user,
                    "2FA_ENABLED",
                    AuditLog.EventStatus.SUCCESS,
                    "Two-factor authentication enabled successfully",
                    request);

            redirectAttributes.addFlashAttribute("success", "Two-factor authentication enabled successfully!");
            return "redirect:/customer/security/settings";

        } catch (Exception e) {
            // Log failure
            auditLogService.logSecurity(
                    user,
                    "2FA_ENABLE_FAILED",
                    AuditLog.EventStatus.FAILURE,
                    "Failed to enable 2FA: " + e.getMessage(),
                    request);

            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/customer/security/2fa/setup";
        }
    }

    /**
     * Disable 2FA
     */
    @PostMapping("/2fa/disable")
    public String disable2FA(Authentication authentication,
            @RequestParam String password,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        try {
            twoFactorAuthService.disable2FA(user, password);

            // Log success
            auditLogService.logSecurity(
                    user,
                    "2FA_DISABLED",
                    AuditLog.EventStatus.SUCCESS,
                    "Two-factor authentication disabled",
                    request);

            redirectAttributes.addFlashAttribute("success", "Two-factor authentication disabled");

        } catch (Exception e) {
            // Log failure
            auditLogService.logSecurity(
                    user,
                    "2FA_DISABLE_FAILED",
                    AuditLog.EventStatus.FAILURE,
                    "Failed to disable 2FA: " + e.getMessage(),
                    request);

            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/customer/security/settings";
    }

    /**
     * Regenerate backup codes
     */
    @PostMapping("/2fa/regenerate-backup-codes")
    public String regenerateBackupCodes(Authentication authentication,
            Model model,
            HttpServletRequest request) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        try {
            String[] backupCodes = twoFactorAuthService.regenerateBackupCodes(user);

            // Log success
            auditLogService.logSecurity(
                    user,
                    "2FA_BACKUP_CODES_REGENERATED",
                    AuditLog.EventStatus.SUCCESS,
                    "Backup codes regenerated",
                    request);

            model.addAttribute("backupCodes", backupCodes);
            model.addAttribute("success", "Backup codes regenerated successfully");

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }

        return "customer/security/security-settings";
    }

    @PostMapping("/password/request-otp")
    public String requestPasswordOtp(@RequestParam(required = false) String source,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        try {
            otpService.generatePasswordChangeOtp(user.getEmail());
            redirectAttributes.addFlashAttribute("success", "Verification code sent to your email.");
            redirectAttributes.addFlashAttribute("showOtpInput", true);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "profile".equals(source) ? "redirect:/customer/profile" : "redirect:/customer/security/settings";
    }

    @PostMapping("/password/verify-otp")
    public String verifyPasswordOtp(@RequestParam String otp,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            @RequestParam(required = false) String source,
            Authentication authentication,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        try {
            if (!newPassword.equals(confirmPassword)) {
                throw new RuntimeException("Passwords do not match");
            }

            // Validate OTP
            if (!otpService.validateOtp(user.getEmail(), otp, com.chefsystem.entity.Otp.OtpPurpose.PASSWORD_CHANGE)) {
                throw new RuntimeException("Invalid or expired verification code");
            }

            String encodedPassword = passwordEncoder.encode(newPassword);

            // Update User shadow
            user.setPassword(encodedPassword);
            user.setLastPasswordChange(java.time.LocalDateTime.now());
            userRepository.save(user);

            // Update Customer entity
            com.chefsystem.entity.Customer customer = customerRepository.findByEmail(user.getEmail()).orElse(null);
            if (customer != null) {
                customer.setPasswordHash(encodedPassword);
                customerRepository.save(customer);
            }

            // Mark OTP as used
            otpService.markOtpAsUsed(user.getEmail(), otp, com.chefsystem.entity.Otp.OtpPurpose.PASSWORD_CHANGE);

            auditLogService.logSecurity(
                    user,
                    "PASSWORD_CHANGED_SECURE",
                    AuditLog.EventStatus.SUCCESS,
                    "Password changed successfully via OTP",
                    request);

            redirectAttributes.addFlashAttribute("success", "Password updated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            redirectAttributes.addFlashAttribute("showOtpInput", true);
        }
        return "profile".equals(source) ? "redirect:/customer/profile" : "redirect:/customer/security/settings";
    }
}
