package com.chefsystem.controller;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.ChefReview;
import com.chefsystem.security.CustomerUserDetails;
import com.chefsystem.service.ChefBookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customer/bookings")
@RequiredArgsConstructor
public class CustomerReviewController {

    private final ChefBookingService chefBookingService;

    @PostMapping("/{id}/complete")
    public String completeBooking(@PathVariable Long id,
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            RedirectAttributes ra) {
        try {
            chefBookingService.customerCompleteService(id, userDetails.getCustomer().getId());
            ra.addFlashAttribute("success", "Service marked as completed. Please leave a review!");
            return "redirect:/customer/bookings/" + id + "/review";
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/customer/dashboard";
        }
    }

    @GetMapping("/{id}/review")
    public String showReviewForm(@PathVariable Long id, Model model) {
        Booking booking = chefBookingService.getBookingDetails(id);
        ChefReview review = chefBookingService.getReview(id);

        model.addAttribute("booking", booking);
        model.addAttribute("review", review != null ? review : new ChefReview());
        model.addAttribute("isEdit", review != null);

        return "customer/booking/review";
    }

    @PostMapping("/{id}/review")
    public String submitReview(@PathVariable Long id,
            @RequestParam Integer rating,
            @RequestParam String comment,
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            RedirectAttributes ra) {
        try {
            chefBookingService.rateChef(id, userDetails.getCustomer().getId(), rating, comment);
            ra.addFlashAttribute("success", "Thank you for your feedback!");
            return "redirect:/customer/dashboard";
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/customer/bookings/" + id + "/review";
        }
    }
}
