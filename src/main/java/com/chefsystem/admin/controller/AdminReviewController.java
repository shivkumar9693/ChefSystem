package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.Review;
import com.chefsystem.admin.service.ChefManagementService;
import com.chefsystem.admin.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/reviews")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminReviewController {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private ChefManagementService chefService;

    @GetMapping
    public String listReviews(@RequestParam(required = false) Long chefId,
            @RequestParam(required = false) Integer rating,
            Model model) {
        model.addAttribute("reviews", reviewService.getAllReviews(chefId, rating));
        model.addAttribute("chefs", chefService.getAllChefs());
        model.addAttribute("selectedChef", chefId);
        model.addAttribute("selectedRating", rating);
        return "admin/review/list";
    }

    @PostMapping("/{id}/hide")
    public String hideReview(@PathVariable Long id, @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        reviewService.hideReview(id, reason);
        redirectAttributes.addFlashAttribute("successMessage", "Review hidden successfully.");
        return "redirect:/admin/reviews";
    }

    @PostMapping("/{id}/flag")
    public String flagReview(@PathVariable Long id, @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        reviewService.flagReview(id, reason);
        redirectAttributes.addFlashAttribute("successMessage", "Review flagged as fake.");
        return "redirect:/admin/reviews";
    }

    @PostMapping("/{id}/delete")
    public String deleteReview(@PathVariable Long id, @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        reviewService.deleteReview(id, reason);
        redirectAttributes.addFlashAttribute("errorMessage", "Review deleted permanently.");
        return "redirect:/admin/reviews";
    }
}
