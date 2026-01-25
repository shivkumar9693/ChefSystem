package com.chefsystem.controller;

import com.chefsystem.service.ChefAuthService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/chef")
@RequiredArgsConstructor
public class ChefAuthController {

    private final ChefAuthService chefAuthService;

    @GetMapping("/login")
    public String loginPage() {
        return "chef/login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "chef/register";
    }

    @PostMapping("/register/send-otp")
    public String sendOtp(@RequestParam String email,
            @RequestParam String phone,
            @RequestParam String fullName,
            @RequestParam String password,
            @RequestParam String city,
            @RequestParam String country,
            @RequestParam String language,
            HttpSession session,
            RedirectAttributes attrs) {
        try {
            chefAuthService.initiateRegistration(email, phone);

            // Store details in session
            session.setAttribute("PENDING_CHEF_EMAIL", email);
            session.setAttribute("PENDING_CHEF_PHONE", phone);
            session.setAttribute("PENDING_CHEF_FULLNAME", fullName);
            session.setAttribute("PENDING_CHEF_PASSWORD", password);
            session.setAttribute("PENDING_CHEF_CITY", city);
            session.setAttribute("PENDING_CHEF_COUNTRY", country);
            session.setAttribute("PENDING_CHEF_LANGUAGE", language);

            attrs.addFlashAttribute("email", email);
            attrs.addFlashAttribute("success", "OTP sent to your email!");
            return "redirect:/chef/verify-otp";
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            attrs.addFlashAttribute("error", "This email or phone number is already registered.");
            return "redirect:/chef/register";
        } catch (Exception e) {
            attrs.addFlashAttribute("error", e.getMessage());
            return "redirect:/chef/register";
        }
    }

    @GetMapping("/verify-otp")
    public String verifyOtpPage(@ModelAttribute("email") String email, HttpSession session,
            Model model) {
        String sessionEmail = (String) session.getAttribute("PENDING_CHEF_EMAIL");
        if (email == null || email.isEmpty()) {
            email = sessionEmail;
        }
        if (email == null) {
            return "redirect:/chef/register";
        }
        model.addAttribute("email", email);
        return "chef/verify-otp";
    }

    @PostMapping("/verify-otp")
    public String verifyOtp(@RequestParam String email,
            @RequestParam String otp,
            HttpSession session,
            RedirectAttributes attrs) {
        try {
            String sessionEmail = (String) session.getAttribute("PENDING_CHEF_EMAIL");
            if (sessionEmail == null || !sessionEmail.equalsIgnoreCase(email)) {
                throw new RuntimeException("Session expired or invalid email");
            }

            String fullName = (String) session.getAttribute("PENDING_CHEF_FULLNAME");
            String password = (String) session.getAttribute("PENDING_CHEF_PASSWORD");
            String city = (String) session.getAttribute("PENDING_CHEF_CITY");
            String country = (String) session.getAttribute("PENDING_CHEF_COUNTRY");
            String language = (String) session.getAttribute("PENDING_CHEF_LANGUAGE");
            String phone = (String) session.getAttribute("PENDING_CHEF_PHONE");

            if (fullName == null || password == null) {
                throw new RuntimeException("Registration details missing. Please register again.");
            }

            chefAuthService.verifyOtpAndCreateAccount(email, otp, fullName, password, city, country, language);

            // Clear session
            session.removeAttribute("PENDING_CHEF_EMAIL");
            session.removeAttribute("PENDING_CHEF_PHONE");
            session.removeAttribute("PENDING_CHEF_FULLNAME");
            session.removeAttribute("PENDING_CHEF_PASSWORD");
            session.removeAttribute("PENDING_CHEF_CITY");
            session.removeAttribute("PENDING_CHEF_COUNTRY");
            session.removeAttribute("PENDING_CHEF_LANGUAGE");

            attrs.addFlashAttribute("success", "Registration successful! Please login.");
            return "redirect:/chef/login";
        } catch (Exception e) {
            attrs.addFlashAttribute("error", e.getMessage());
            attrs.addFlashAttribute("email", email);
            return "redirect:/chef/verify-otp";
        }
    }

    @GetMapping("/forgot-password")
    public String showForgotPasswordForm() {
        return "chef/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam String email, RedirectAttributes ra, Model model) {
        try {
            chefAuthService.initiateForgotPassword(email);
            ra.addFlashAttribute("message", "OTP sent to your email.");
            return "redirect:/chef/reset-password?email=" + email;
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "chef/forgot-password";
        }
    }

    @GetMapping("/reset-password")
    public String showResetPasswordForm(@RequestParam(required = false) String email, Model model) {
        model.addAttribute("email", email);
        return "chef/reset-password";
    }

    @PostMapping("/reset-password")
    public String processResetPassword(@RequestParam String email,
            @RequestParam String otp,
            @RequestParam String newPassword,
            RedirectAttributes ra, Model model) {
        try {
            chefAuthService.resetPassword(email, otp, newPassword);
            ra.addFlashAttribute("success", "Password reset successfully! Please login.");
            return "redirect:/chef/login";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("email", email);
            return "chef/reset-password";
        }
    }
}
