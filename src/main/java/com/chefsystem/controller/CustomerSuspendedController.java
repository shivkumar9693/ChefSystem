package com.chefsystem.controller;

import com.chefsystem.entity.Customer;
import com.chefsystem.entity.CustomerStatus;
import com.chefsystem.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/customer")
@RequiredArgsConstructor
public class CustomerSuspendedController {

    private final CustomerRepository customerRepository;

    @GetMapping("/suspended")
    public String suspended(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/customer/login";
        }

        Customer customer = customerRepository.findByEmail(userDetails.getUsername()).orElse(null);
        if (customer == null) {
            return "redirect:/customer/login";
        }

        CustomerStatus status = customer.getStatus();

        // If not suspended or banned, redirect back to dashboard
        if (status != CustomerStatus.SUSPENDED && status != CustomerStatus.BANNED) {
            return "redirect:/customer/dashboard";
        }

        if (status == CustomerStatus.BANNED) {
            model.addAttribute("title", "Account Banned");
            model.addAttribute("icon", "🚫");
            model.addAttribute("message", "Your account has been permanently banned due to policy violations.");
        } else {
            model.addAttribute("title", "Account Suspended");
            model.addAttribute("icon", "⛔");
            model.addAttribute("message",
                    "Your account access has been restricted. Please contact support if you believe this is an error.");
        }

        return "customer/suspended";
    }
}
