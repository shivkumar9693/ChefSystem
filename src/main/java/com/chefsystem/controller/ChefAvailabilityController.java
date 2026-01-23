package com.chefsystem.controller;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.AvailabilityStatus;
import com.chefsystem.repository.ChefAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/chef/availability")
@RequiredArgsConstructor
public class ChefAvailabilityController {

    private final ChefAccountRepository chefRepository;
    private final com.chefsystem.service.ChefAvailabilityService availabilityService;

    @PostMapping
    public String updateStatus(Authentication authentication,
            @RequestParam AvailabilityStatus status) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserDetails)) {
            return "redirect:/login";
        }
        String email = ((UserDetails) authentication.getPrincipal()).getUsername();
        ChefAccount chef = chefRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found"));

        availabilityService.updateChefStatus(chef.getId(), status);
        return "redirect:/chef/dashboard";
    }

    @GetMapping
    public String availabilityPage(Model model, Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserDetails)) {
            return "redirect:/login"; // Or /chef/login if separate
        }
        String email = ((UserDetails) authentication.getPrincipal()).getUsername();
        ChefAccount chef = chefRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found"));

        model.addAttribute("chef", chef);
        model.addAttribute("currentStatus", chef.getAvailabilityStatus());
        model.addAttribute("statuses", AvailabilityStatus.values());

        return "chef/availability";
    }
}
