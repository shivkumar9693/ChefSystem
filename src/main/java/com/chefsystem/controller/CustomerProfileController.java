package com.chefsystem.controller;

import com.chefsystem.entity.Customer;
import com.chefsystem.repository.CustomerRepository;
import com.chefsystem.security.CustomerUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customer/profile")
@RequiredArgsConstructor
public class CustomerProfileController {

    private final CustomerRepository customerRepository;

    @GetMapping
    public String viewProfile(@AuthenticationPrincipal CustomerUserDetails userDetails, Model model) {
        if (userDetails == null)
            return "redirect:/login";

        Customer customer = customerRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        model.addAttribute("user", customer);
        return "customer/profile/edit";
    }

    @PostMapping("/update")
    public String updateProfile(@AuthenticationPrincipal CustomerUserDetails userDetails,
            @ModelAttribute Customer formData,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        if (userDetails == null)
            return "redirect:/login";

        Customer customer = customerRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        customer.setFullName(formData.getFullName());
        customer.setPhone(formData.getPhone());
        customer.setCity(formData.getCity());
        customer.setCountry(formData.getCountry());
        customer.setPreferredLanguage(formData.getPreferredLanguage());
        customer.setCurrentAddress(formData.getCurrentAddress());

        customer = customerRepository.save(customer);

        // Refresh authentication in session to update dashboard and sidebar immediately
        CustomerUserDetails newUserDetails = new CustomerUserDetails(customer);
        UsernamePasswordAuthenticationToken newAuth = new UsernamePasswordAuthenticationToken(
                newUserDetails,
                authentication.getCredentials(),
                authentication.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(newAuth);

        redirectAttributes.addFlashAttribute("success", "Profile updated successfully!");
        return "redirect:/customer/profile";
    }
}
