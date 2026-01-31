package com.chefsystem.controller;

import com.chefsystem.dto.CustomerRegistrationDTO;
import com.chefsystem.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
@RequiredArgsConstructor
public class CustomerAuthController {

    private final CustomerService customerService;

    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("customer", new CustomerRegistrationDTO());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute CustomerRegistrationDTO dto, jakarta.servlet.http.HttpSession session,
            RedirectAttributes ra, Model model) {
        try {
            customerService.initiateRegistration(dto.getEmail(), dto.getPhone());

            // Store registration details in session until OTP is verified
            session.setAttribute("PENDING_CUSTOMER_REG", dto);

            ra.addFlashAttribute("message", "A verification code has been sent to your email.");
            return "redirect:/auth/verify?email=" + dto.getEmail();
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("customer", dto);
            return "auth/register";
        }
    }

    @GetMapping("/verify")
    public String showVerifyForm(@RequestParam(required = false) String email, Model model) {
        model.addAttribute("email", email);
        return "auth/verify-otp";
    }

    @PostMapping("/verify")
    public String verifyOtp(@RequestParam String email, @RequestParam String otp,
            jakarta.servlet.http.HttpSession session, RedirectAttributes ra, Model model) {
        try {
            CustomerRegistrationDTO dto = (CustomerRegistrationDTO) session.getAttribute("PENDING_CUSTOMER_REG");
            if (dto == null || !dto.getEmail().equalsIgnoreCase(email)) {
                throw new RuntimeException("Registration session expired or invalid email.");
            }

            customerService.completeRegistration(dto, otp);

            // Success - Clear sessions
            session.removeAttribute("PENDING_CUSTOMER_REG");

            ra.addFlashAttribute("message", "Account verified! You can now login.");
            return "redirect:/auth/login";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("email", email);
            return "auth/verify-otp";
        }
    }

    @PostMapping("/resend-otp")
    public String resendOtp(@RequestParam String email, RedirectAttributes ra, Model model) {
        try {
            customerService.resendOtp(email);
            ra.addFlashAttribute("message", "A new code has been sent to your email.");
            return "redirect:/auth/verify?email=" + email;
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("email", email);
            return "auth/verify-otp";
        }
    }

    @GetMapping("/login")
    public String showLoginForm() {
        return "auth/login";
    }

    @GetMapping("/forgot-password")
    public String showForgotPasswordForm() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam String email, RedirectAttributes ra, Model model) {
        try {
            customerService.initiateForgotPassword(email);
            ra.addFlashAttribute("message", "OTP sent to your email.");
            return "redirect:/auth/reset-password?email=" + email;
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "auth/forgot-password";
        }
    }

    @GetMapping("/reset-password")
    public String showResetPasswordForm(@RequestParam(required = false) String email, Model model) {
        model.addAttribute("email", email);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String processResetPassword(@RequestParam String email,
            @RequestParam String otp,
            @RequestParam String newPassword,
            RedirectAttributes ra, Model model) {
        try {
            customerService.resetPassword(email, otp, newPassword);
            ra.addFlashAttribute("message", "Password reset successfully! Please login.");
            return "redirect:/auth/login";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("email", email);
            return "auth/reset-password";
        }
    }
}
