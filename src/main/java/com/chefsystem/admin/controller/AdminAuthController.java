package com.chefsystem.admin.controller;

import com.chefsystem.entity.AdminUser;
import com.chefsystem.entity.OtpPurpose;
import com.chefsystem.repository.AdminUserRepository;
import com.chefsystem.security.AdminAuthSuccessHandler;
import com.chefsystem.service.OtpService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AdminAuthController {

    private final OtpService otpService;
    private final AdminUserRepository adminUserRepository;

    private final com.chefsystem.service.AdminAccountService adminAccountService;

    @GetMapping("/admin/login")
    public String loginPage(@RequestParam(required = false) String email,
            @RequestParam(required = false) String captcha,
            HttpSession session, Model model) {

        if (email != null && (captcha != null || adminAccountService.shouldShowCaptcha(email))) {
            int num1 = new java.util.Random().nextInt(10);
            int num2 = new java.util.Random().nextInt(10);
            session.setAttribute(com.chefsystem.security.CaptchaValidationFilter.SESSION_CAPTCHA_EXPECTED,
                    String.valueOf(num1 + num2));
            model.addAttribute("captchaQuestion", num1 + " + " + num2 + " = ?");
            model.addAttribute("showCaptcha", true);
            model.addAttribute("email", email);
        }

        return "login";
    }

    @GetMapping("/admin/2fa")
    public String twoFactorPage(HttpSession session, Model model) {
        String email = (String) session.getAttribute(AdminAuthSuccessHandler.SESSION_2FA_EMAIL);
        if (email == null) {
            return "redirect:/admin/login";
        }
        model.addAttribute("maskedEmail", maskEmail(email));
        return "admin/auth/2fa";
    }

    @PostMapping("/admin/2fa")
    public String verifyTwoFactor(@RequestParam String otp, HttpSession session,
            RedirectAttributes redirectAttributes) {
        String email = (String) session.getAttribute(AdminAuthSuccessHandler.SESSION_2FA_EMAIL);
        if (email == null) {
            return "redirect:/admin/login";
        }

        try {
            AdminUser admin = adminUserRepository.findByEmailIgnoreCase(email)
                    .orElseThrow(() -> new RuntimeException("Admin not found"));

            otpService.verifyLatestOrThrow(admin, OtpPurpose.TWO_FACTOR, otp);

            // If we get here, OTP is valid
            session.setAttribute(AdminAuthSuccessHandler.SESSION_2FA_VERIFIED, Boolean.TRUE);
            return "redirect:/admin/dashboard";

        } catch (Exception e) {
            // OTP verification failed
            redirectAttributes.addFlashAttribute("error", "Invalid or expired OTP.");
            return "redirect:/admin/2fa";
        }
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@"))
            return email;
        int atIndex = email.indexOf("@");
        if (atIndex <= 3)
            return "****" + email.substring(atIndex);
        return email.substring(0, 3) + "****" + email.substring(atIndex);
    }
}
