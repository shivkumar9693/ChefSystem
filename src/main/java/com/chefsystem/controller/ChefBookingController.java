package com.chefsystem.controller;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.Invoice;
import com.chefsystem.service.ChefBookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/chef/booking")
@RequiredArgsConstructor
public class ChefBookingController {

    private final ChefBookingService bookingService;

    @GetMapping
    public String index() {
        return "redirect:/chef/dashboard";
    }

    @GetMapping("/{id}")
    public String viewBookingDetails(@PathVariable Long id, Model model,
            @AuthenticationPrincipal UserDetails userDetails) {
        Booking booking = bookingService.getBookingDetails(id);

        // Security check
        if (!booking.getChef().getEmail().equals(userDetails.getUsername())) {
            return "redirect:/chef/dashboard";
        }

        model.addAttribute("booking", booking);
        model.addAttribute("invoice", bookingService.getInvoice(id));
        model.addAttribute("apiKey", "YOUR_GOOGLE_MAPS_API_KEY_HERE"); // Ideally from config

        return "chef/booking-details";
    }

    @PostMapping("/{id}/accept")
    public String acceptBooking(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes attrs) {
        try {
            bookingService.updateBookingStatus(id, com.chefsystem.entity.BookingStatus.ACCEPTED,
                    userDetails.getUsername(), false, null);
            attrs.addFlashAttribute("success", "Booking accepted.");
        } catch (Exception e) {
            attrs.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/chef/booking/" + id;
    }

    @PostMapping("/{id}/reject")
    public String rejectBooking(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes attrs) {
        try {
            bookingService.updateBookingStatus(id, com.chefsystem.entity.BookingStatus.REJECTED,
                    userDetails.getUsername(), false, null);
            attrs.addFlashAttribute("success", "Booking rejected.");
        } catch (Exception e) {
            attrs.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/chef/booking/" + id;
    }

    @PostMapping("/{id}/start")
    public String startService(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes attrs) {
        try {
            bookingService.updateBookingStatus(id, com.chefsystem.entity.BookingStatus.IN_PROGRESS,
                    userDetails.getUsername(), false, null);
            attrs.addFlashAttribute("success", "Service started.");
        } catch (Exception e) {
            attrs.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/chef/booking/" + id;
    }

    @PostMapping("/{id}/complete")
    public String completeService(@PathVariable Long id,
            @RequestParam(required = false, defaultValue = "false") boolean force,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes attrs) {
        try {
            bookingService.updateBookingStatus(id, com.chefsystem.entity.BookingStatus.COMPLETED,
                    userDetails.getUsername(), force, reason);
            attrs.addFlashAttribute("success", "Service completed & invoice generated.");
        } catch (Exception e) {
            attrs.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/chef/booking/" + id;
    }
}
