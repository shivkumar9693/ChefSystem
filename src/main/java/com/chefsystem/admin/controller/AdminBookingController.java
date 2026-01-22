package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.Booking;
import com.chefsystem.admin.entity.User;
import com.chefsystem.admin.service.BookingService;
import com.chefsystem.admin.service.ChefManagementService;
import com.chefsystem.admin.service.UserManagementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/admin/bookings")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminBookingController {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private ChefManagementService chefService; // To list chefs for filter/override

    @Autowired
    private UserManagementService userService; // To list users

    // FR-5.1.1 View All + Filtering (FR-5.1.3 - FR-5.1.6)
    @GetMapping
    public String listBookings(@RequestParam(required = false) Booking.BookingStatus status,
            @RequestParam(required = false) Long chefId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model) {

        java.util.List<User> users = userService.getAllCustomers();
        model.addAttribute("users", users);
        model.addAttribute("bookings", bookingService.getAllBookings(status, chefId, userId, date));

        // Filter options
        model.addAttribute("chefs", chefService.getAllChefs());
        // For users, maybe just search or top 50, avoiding load all if many users.
        // Simplified: list all.
        model.addAttribute("users", userService.getAllCustomers());
        model.addAttribute("statuses", Booking.BookingStatus.values());

        // Preserve selection
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedChef", chefId);
        model.addAttribute("selectedUser", userId);
        model.addAttribute("selectedDate", date);

        return "admin/booking/list";
    }

    // FR-5.1.2 View Details + FR-5.1.18 Logs
    @GetMapping("/{id}")
    public String bookingDetails(@PathVariable Long id, Model model) {
        Booking booking = bookingService.getBookingById(id);
        model.addAttribute("booking", booking);
        model.addAttribute("auditLogs", bookingService.getAuditLogs(id));
        model.addAttribute("allChefs", chefService.getAllChefs()); // For override dropdown
        model.addAttribute("allStatuses", Booking.BookingStatus.values());
        return "admin/booking/detail";
    }

    // FR-5.1.13 Manual Override
    @PostMapping("/{id}/update")
    public String updateBooking(@PathVariable Long id,
            @RequestParam(required = false) Booking.BookingStatus status,
            @RequestParam(required = false) Long chefId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime scheduledDate,
            RedirectAttributes redirectAttributes) {
        bookingService.updateBooking(id, status, chefId, scheduledDate);
        redirectAttributes.addFlashAttribute("successMessage", "Booking updated successfully.");
        return "redirect:/admin/bookings/" + id;
    }

    // FR-5.1.14 Force Cancel
    @PostMapping("/{id}/cancel")
    public String cancelBooking(@PathVariable Long id, @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        bookingService.forceCancelBooking(id, reason);
        redirectAttributes.addFlashAttribute("errorMessage", "Booking cancelled forcefully.");
        return "redirect:/admin/bookings/" + id;
    }

    // FR-5.1.16 Refund
    @PostMapping("/{id}/refund")
    public String processRefund(@PathVariable Long id,
            @RequestParam boolean fullRefund,
            @RequestParam(required = false, defaultValue = "0") double amount,
            RedirectAttributes redirectAttributes) {
        bookingService.processRefund(id, fullRefund, amount);
        redirectAttributes.addFlashAttribute("successMessage", "Refund processed.");
        return "redirect:/admin/bookings/" + id;
    }
}
