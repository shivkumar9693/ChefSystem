package com.chefsystem.controller;

import com.chefsystem.dto.ChefProfileViewDTO;
import com.chefsystem.service.ChefProfileViewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/customer")
@RequiredArgsConstructor
public class PublicChefProfileController {

    private final ChefProfileViewService chefProfileViewService;

    // FR-28: Search Integration -> Link to profile
    @GetMapping("/book-chef/{id}")
    public String viewChefProfile(@PathVariable Long id,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String source, Model model) {
        try {
            ChefProfileViewDTO chef = chefProfileViewService.getChefProfile(id);
            model.addAttribute("chef", chef);

            // Determine Back Link
            boolean isMap = "map".equalsIgnoreCase(source);
            model.addAttribute("backLink", isMap ? "/customer/map-search" : "/customer/browse-chefs");
            model.addAttribute("backLabel", isMap ? "Back to Map" : "Back to Search");

            return "customer/profile/view";
        } catch (Exception e) {
            return "redirect:/customer/browse-chefs?error=ChefNotFound";
        }
    }
}
