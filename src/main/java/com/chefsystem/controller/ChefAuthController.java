package com.chefsystem.controller;

import com.chefsystem.service.ChefAuthService;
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
    public String sendOtp(@RequestParam String email, @RequestParam String phone, RedirectAttributes attrs) {
        try {
            chefAuthService.initiateRegistration(email, phone);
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
    public String verifyOtpPage(@ModelAttribute("email") String email, Model model) {
        model.addAttribute("email", email);
        return "chef/verify-otp";
    }

    @PostMapping("/verify-otp")
    public String verifyOtp(@RequestParam String email,
            @RequestParam String otp,
            @RequestParam String fullName,
            @RequestParam String password,
            @RequestParam String city,
            @RequestParam String country,
            @RequestParam String language,
            RedirectAttributes attrs) {
        try {
            chefAuthService.verifyOtpAndCreateAccount(email, otp, fullName, password, city, country, language);
            attrs.addFlashAttribute("success", "Registration successful! Please login.");
            return "redirect:/chef/login";
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            attrs.addFlashAttribute("error", "This email or phone number is already registered.");
            attrs.addFlashAttribute("email", email);
            return "redirect:/chef/verify-otp";
        } catch (Exception e) {
            attrs.addFlashAttribute("error", e.getMessage());
            attrs.addFlashAttribute("email", email);
            return "redirect:/chef/verify-otp";
        }
    }

}
