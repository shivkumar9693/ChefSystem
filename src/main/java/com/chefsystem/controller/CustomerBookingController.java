package com.chefsystem.controller;

import com.chefsystem.dto.booking.BookingRequestDTO;
import com.chefsystem.dto.booking.BookingSummaryDTO;
import com.chefsystem.dto.booking.TimeSlotDTO;
import com.chefsystem.entity.Booking;
import com.chefsystem.security.CustomerUserDetails;
import com.chefsystem.service.ChefBookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/customer")
@RequiredArgsConstructor
public class CustomerBookingController {

    private final ChefBookingService chefBookingService;
    private final com.chefsystem.service.CustomerLocationService customerLocationService;

    // Page: Booking Wizard
    @GetMapping("/book-chef/{id}/create")
    public String showBookingWizard(@PathVariable Long id,
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            Model model) {
        model.addAttribute("chefId", id);
        model.addAttribute("customer", customerLocationService.getCustomer(userDetails.getCustomer().getId()));
        return "customer/booking/wizard";
    }

    // API: Get Slots (AJAX)
    @GetMapping("/api/bookings/slots")
    @ResponseBody
    public ResponseEntity<List<TimeSlotDTO>> getSlots(@RequestParam Long chefId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(chefBookingService.getAvailableSlots(chefId, date));
    }

    // API: Calculate Price (AJAX)
    @GetMapping("/api/bookings/price")
    @ResponseBody
    public ResponseEntity<BookingSummaryDTO> getPrice(@RequestParam Long chefId, @RequestParam Integer hours) {
        return ResponseEntity.ok(chefBookingService.calculateBookingCost(chefId, hours));
    }

    // Action: Confirm Booking
    @PostMapping("/book-chef/confirm")
    public String confirmBooking(@AuthenticationPrincipal CustomerUserDetails userDetails,
            @ModelAttribute BookingRequestDTO request,
            Model model) {
        try {
            Long customerId = userDetails.getCustomer().getId();
            Booking booking = chefBookingService.createBooking(customerId, request);
            return "redirect:/customer/bookings/success?id=" + booking.getId();
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("chefId", request.getChefId());
            return "customer/booking/wizard";
        }
    }

    // Page: Success
    @GetMapping("/bookings/success")
    public String showSuccess(@RequestParam Long id, Model model) {
        model.addAttribute("bookingId", id);
        return "customer/booking/success";
    }
}
