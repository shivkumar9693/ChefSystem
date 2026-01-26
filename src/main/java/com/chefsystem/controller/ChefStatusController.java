package com.chefsystem.controller;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefStatus;
import com.chefsystem.repository.ChefAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/chef")
@RequiredArgsConstructor
public class ChefStatusController {

    private final ChefAccountRepository chefAccountRepository;

    @GetMapping("/suspended")
    public String suspended(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/chef/login";
        }

        ChefAccount chef = chefAccountRepository.findByEmail(userDetails.getUsername()).orElse(null);
        if (chef == null) {
            return "redirect:/chef/login";
        }

        ChefStatus status = chef.getAccountStatus();

        // If not suspended, redirect back to dashboard
        if (status != ChefStatus.SUSPENDED && status != ChefStatus.BANNED && status != ChefStatus.BLOCKED) {
            return "redirect:/chef/dashboard";
        }

        if (status == com.chefsystem.entity.ChefStatus.BANNED) {
            model.addAttribute("title", "Account Banned");
            model.addAttribute("icon", "🚫");
            model.addAttribute("message", "Your account has been permanently banned due to policy violations.");
        } else if (status == com.chefsystem.entity.ChefStatus.BLOCKED) {
            model.addAttribute("title", "Account Locked");
            model.addAttribute("icon", "🔒");
            model.addAttribute("message", "Your account has been locked for security reasons.");
        } else {
            model.addAttribute("title", "Account Suspended");
            model.addAttribute("icon", "⛔");
            model.addAttribute("message",
                    "Your account access has been restricted. This may be due to a pending data deletion request or administrative action.");
        }

        return "chef/suspended";
    }
}
