package com.chefsystem.controller;

import com.chefsystem.service.ChefDashboardService;
import com.chefsystem.entity.AvailabilityStatus;
import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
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
    private final com.chefsystem.service.ChefPayoutService payoutService;
    private final com.chefsystem.service.NotificationService notificationService;
    private final com.chefsystem.admin.service.ContentService contentService;

    @GetMapping("/dashboard")
    public String dashboard(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();

        model.addAttribute("chef", dashboardService.getChefProfile(email));
        model.addAttribute("upcomingBookings", dashboardService.getUpcomingBookings(email));
        model.addAttribute("pastBookings", dashboardService.getPastBookings(email));
        model.addAttribute("earnings", payoutService.getEarningsSummary(email));
        model.addAttribute("banners", contentService.getActiveBanners());

        // Add Notifications for Dashboard Display
        model.addAttribute("recentNotifications",
                notificationService.getNotifications(email).stream().limit(3).toList());
        model.addAttribute("unreadCount", notificationService.getUnreadCount(email));

        model.addAttribute("pageTitle", "Chef Dashboard");

        // Pass enums for views
        model.addAttribute("availabilityStatuses", AvailabilityStatus.values());
        model.addAttribute("bookingStatuses", BookingStatus.values());

        return "chef/dashboard";
    }

    // Moved to ChefAvailabilityController to avoid ambiguous mapping
    // @PostMapping("/availability")
    // public String updateAvailability(...)

    @PostMapping("/booking/{id}/status")
    public String updateBookingStatus(@PathVariable Long id,
            @RequestParam BookingStatus status,
            @RequestParam(required = false, defaultValue = "false") boolean force,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            dashboardService.updateBookingStatus(id, status, userDetails.getUsername(), force, reason);
            redirectAttributes.addFlashAttribute("success", "Booking updated to " + status);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/chef/dashboard";
    }
}
