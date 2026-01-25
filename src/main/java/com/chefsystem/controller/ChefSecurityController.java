package com.chefsystem.controller;

import com.chefsystem.service.ChefDashboardService;
import com.chefsystem.service.ChefSecurityService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/chef/security")
@RequiredArgsConstructor
public class ChefSecurityController {

    private final ChefSecurityService securityService;
    private final ChefDashboardService dashboardService;

    @GetMapping
    public String viewSecurity(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();
        model.addAttribute("chef", dashboardService.getChefProfile(email));
        model.addAttribute("is2faEnabled", securityService.isTwoFactorEnabled(email));
        return "chef/security";
    }

    @PostMapping("/2fa/toggle")
    public String toggle2fa(@RequestParam(defaultValue = "false") boolean enable,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        securityService.enableTwoFactor(userDetails.getUsername(), enable);
        redirectAttributes.addFlashAttribute("success",
                "Two-Factor Authentication " + (enable ? "enabled" : "disabled"));
        return "redirect:/chef/security";
    }

    @PostMapping("/data-deletion")
    public String requestDeletion(@AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        securityService.requestDataDeletion(userDetails.getUsername());
        redirectAttributes.addFlashAttribute("success", "Data deletion request submitted.");
        return "redirect:/chef/security";
    }

    @PostMapping("/gdpr-consent")
    public String updateGdpr(@RequestParam(defaultValue = "false") boolean consent,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        securityService.updateGdprConsent(userDetails.getUsername(), consent);
        redirectAttributes.addFlashAttribute("success", "Privacy settings updated.");
        return "redirect:/chef/security";
    }

    @PostMapping("/password/request-otp")
    public String requestPasswordOtp(@AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            securityService.requestPasswordChangeOtp(userDetails.getUsername());
            redirectAttributes.addFlashAttribute("success", "Verification code sent to your email.");
            redirectAttributes.addFlashAttribute("showOtpInput", true);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/chef/security";
    }

    @PostMapping("/password/verify-otp")
    public String verifyPasswordOtp(@RequestParam String otp,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            if (!newPassword.equals(confirmPassword)) {
                throw new RuntimeException("Passwords do not match");
            }
            securityService.verifyOtpAndChangePassword(userDetails.getUsername(), otp, newPassword);
            redirectAttributes.addFlashAttribute("success", "Password updated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            redirectAttributes.addFlashAttribute("showOtpInput", true);
        }
        return "redirect:/chef/security";
    }

    @PostMapping("/change-password")
    public String changePassword(@RequestParam String currentPassword,
            @RequestParam String newPassword,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            securityService.changePassword(userDetails.getUsername(), currentPassword, newPassword);
            redirectAttributes.addFlashAttribute("success", "Password changed successfully.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/chef/security";
    }
}
