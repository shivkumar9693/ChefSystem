package com.chefsystem.controller;

import com.chefsystem.service.ChefDashboardService;
import com.chefsystem.entity.AvailabilityStatus;
import com.chefsystem.admin.entity.Booking;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/chef")
@RequiredArgsConstructor
public class ChefDashboardController {

    private final ChefDashboardService dashboardService;

    @GetMapping("/dashboard")
    public String dashboard(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();

        model.addAttribute("chef", dashboardService.getChefProfile(email));
        model.addAttribute("upcomingBookings", dashboardService.getUpcomingBookings(email));
        model.addAttribute("pastBookings", dashboardService.getPastBookings(email));
        model.addAttribute("earnings", dashboardService.getEarningsSummary(email));
        model.addAttribute("pageTitle", "Chef Dashboard");

        // Pass enums for views
        model.addAttribute("availabilityStatuses", AvailabilityStatus.values());
        model.addAttribute("bookingStatuses", Booking.BookingStatus.values());

        return "chef/dashboard";
    }

    @PostMapping("/availability")
    public String updateAvailability(@RequestParam AvailabilityStatus status,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            dashboardService.toggleAvailability(userDetails.getUsername(), status);
            redirectAttributes.addFlashAttribute("success", "Availability updated to " + status);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to update availability");
        }
        return "redirect:/chef/dashboard";
    }

    @PostMapping("/booking/{id}/status")
    public String updateBookingStatus(@PathVariable Long id,
            @RequestParam Booking.BookingStatus status,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            dashboardService.updateBookingStatus(id, status, userDetails.getUsername());
            redirectAttributes.addFlashAttribute("success", "Booking updated to " + status);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating booking: " + e.getMessage());
        }
        return "redirect:/chef/dashboard";
    }
}
