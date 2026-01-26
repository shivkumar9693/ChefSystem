package com.chefsystem.controller;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.service.ChefProfileService;
import com.chefsystem.admin.service.ContentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/chef/profile")
@RequiredArgsConstructor
public class ChefProfileController {

    private final ChefProfileService chefProfileService;
    private final ContentService contentService;
    private final ChefAccountRepository chefRepository;

    @org.springframework.beans.factory.annotation.Value("${google.maps.api.key}")
    private String googleMapsApiKey;

    @GetMapping
    public String viewProfile(@AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails user,
            Model model) {
        ChefAccount chef = chefRepository.findByEmail(user.getUsername()).orElseThrow();
        model.addAttribute("chef", chef);
        model.addAttribute("googleMapsApiKey", googleMapsApiKey);

        // Fetch active cuisines for selection
        java.util.List<com.chefsystem.admin.entity.Cuisine> allCuisines = contentService.getAllCuisines().stream()
                .filter(com.chefsystem.admin.entity.Cuisine::isActive)
                .collect(java.util.stream.Collectors.toList());
        model.addAttribute("allCuisines", allCuisines);

        // Parse current specialties into a Set for easier checking in the view
        java.util.Set<String> chefSpecialties = new java.util.HashSet<>();
        if (chef.getSpecialties() != null && !chef.getSpecialties().isEmpty()) {
            chefSpecialties.addAll(java.util.Arrays.asList(chef.getSpecialties().split("\\s*,\\s*")));
        }
        model.addAttribute("chefSpecialties", chefSpecialties);

        return "chef/profile";
    }

    @PostMapping("/update")
    public String updateProfile(@AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails user,
            @ModelAttribute ChefAccount chefFormData,
            @RequestParam(value = "profilePhoto", required = false) MultipartFile profilePhoto,
            @RequestParam(value = "galleryImages", required = false) java.util.List<MultipartFile> galleryImages,
            @RequestParam(value = "governmentId", required = false) MultipartFile governmentId,
            @RequestParam(value = "hygieneCertificate", required = false) MultipartFile hygieneCertificate,
            RedirectAttributes attrs) {
        try {
            chefProfileService.updateProfile(user.getUsername(), chefFormData, profilePhoto, galleryImages,
                    governmentId, hygieneCertificate);
            attrs.addFlashAttribute("success", "Profile updated successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            attrs.addFlashAttribute("error", "Error updating profile: " + e.getMessage());
        }
        return "redirect:/chef/profile";
    }

    @PostMapping("/gallery/delete")
    public String deleteGalleryImage(
            @AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails user,
            @RequestParam("imageUrl") String imageUrl) {
        chefProfileService.deleteGalleryImage(user.getUsername(), imageUrl);
        return "redirect:/chef/profile";
    }
}
