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

        String title = (status == ChefStatus.BANNED) ? "Account Banned" : "Account Suspended";
        String icon = (status == ChefStatus.BANNED) ? "🚫" : "⛔";
        String message = (status == ChefStatus.BANNED)
                ? "Your chef account has been PERMANENTLY BANNED due to serious policy violations."
                : "Your chef account has been SUSPENDED by the administration.";

        model.addAttribute("title", title);
        model.addAttribute("icon", icon);
        model.addAttribute("message", message);

        return "chef/suspended";
    }
}
