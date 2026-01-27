package com.chefsystem.controller;

import com.chefsystem.entity.Booking;
import com.chefsystem.security.CustomerUserDetails;
import com.chefsystem.service.CustomerBookingHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/customer")
@RequiredArgsConstructor
public class CustomerBookingHistoryController {

    private final CustomerBookingHistoryService bookingHistoryService;

    // FR-8.1: Display upcoming bookings
    @GetMapping("/bookings/upcoming")
    public String showUpcomingBookings(@AuthenticationPrincipal CustomerUserDetails userDetails, Model model) {
        List<Booking> upcomingBookings = bookingHistoryService.getUpcomingBookings(userDetails.getCustomer().getId());
        model.addAttribute("bookings", upcomingBookings);
        model.addAttribute("user", userDetails.getCustomer());
        model.addAttribute("bookingType", "upcoming");
        return "customer/bookings/history";
    }

    // FR-8.2: Display past bookings
    @GetMapping("/bookings/past")
    public String showPastBookings(@AuthenticationPrincipal CustomerUserDetails userDetails, Model model) {
        List<Booking> pastBookings = bookingHistoryService.getPastBookings(userDetails.getCustomer().getId());
        model.addAttribute("bookings", pastBookings);
        model.addAttribute("user", userDetails.getCustomer());
        model.addAttribute("bookingType", "past");
        return "customer/bookings/history";
    }

    // New: Recent Activity View (Unified Hub)
    @GetMapping("/bookings/all")
    public String showAllBookings(@AuthenticationPrincipal CustomerUserDetails userDetails, Model model) {
        List<Booking> allBookings = bookingHistoryService.getAllBookings(userDetails.getCustomer().getId());
        model.addAttribute("bookings", allBookings);
        model.addAttribute("user", userDetails.getCustomer());
        model.addAttribute("bookingType", "all");
        return "customer/bookings/history";
    }

    // FR-8.1.3: Cancel booking
    @PostMapping("/bookings/{id}/cancel")
    public String cancelBooking(@PathVariable Long id,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            RedirectAttributes ra) {
        try {
            bookingHistoryService.cancelBooking(id, userDetails.getCustomer().getId(), reason);
            ra.addFlashAttribute("success", "Booking cancelled successfully. Refund will be processed.");
            return "redirect:/customer/bookings/upcoming";
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/customer/bookings/upcoming";
        }
    }

    // FR-8.2.3 & FR-8.2.4: Rebook from past booking
    @GetMapping("/bookings/{id}/rebook")
    public String rebookChef(@PathVariable Long id,
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            RedirectAttributes ra) {
        try {
            Booking pastBooking = bookingHistoryService.getPastBookings(userDetails.getCustomer().getId())
                    .stream()
                    .filter(b -> b.getId().equals(id))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Booking not found"));

            // Redirect to booking wizard with chef ID pre-filled
            return "redirect:/customer/book-chef/" + pastBooking.getChef().getId() + "/create";
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/customer/bookings/past";
        }
    }

    // FR-8.1.7: View booking details
    @GetMapping("/bookings/{id}/details")
    public String showBookingDetails(@PathVariable Long id,
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            Model model) {
        Booking booking = bookingHistoryService.getBooking(id, userDetails.getCustomer().getId());
        model.addAttribute("booking", booking);
        model.addAttribute("user", userDetails.getCustomer());
        return "customer/bookings/details";
    }
}
