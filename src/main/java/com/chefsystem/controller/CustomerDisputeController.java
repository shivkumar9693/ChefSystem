package com.chefsystem.controller;

import com.chefsystem.admin.entity.Dispute;
import com.chefsystem.admin.service.DisputeService;
import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.security.CustomerUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customer/disputes")
@RequiredArgsConstructor
public class CustomerDisputeController {

    private final DisputeService disputeService;
    private final BookingRepository bookingRepository;
    private final com.chefsystem.service.FileStorageService fileStorageService;

    @PostMapping("/raise")
    public String raiseDispute(@RequestParam Long bookingId,
            @RequestParam String reason,
            @RequestParam(required = false) org.springframework.web.multipart.MultipartFile evidenceFile,
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            RedirectAttributes ra) {
        try {
            Booking booking = bookingRepository.findById(bookingId)
                    .orElseThrow(() -> new RuntimeException("Booking not found"));

            // Security check
            if (!booking.getCustomer().getId().equals(userDetails.getCustomer().getId())) {
                throw new RuntimeException("Unauthorized: This booking belongs to another customer.");
            }

            // Status check
            if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.REJECTED) {
                throw new RuntimeException("Cannot raise dispute for a cancelled or rejected booking.");
            }

            String evidenceUrl = null;
            if (evidenceFile != null && !evidenceFile.isEmpty()) {
                evidenceUrl = fileStorageService.store(evidenceFile);
            }

            disputeService.raiseCustomerDispute(booking, userDetails.getCustomer(), reason, evidenceUrl);

            ra.addFlashAttribute("success", "Dispute raised successfully. Our team will review it.");
            return "redirect:/customer/bookings/" + bookingId + "/details";
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Failed to raise dispute: " + e.getMessage());
            return "redirect:/customer/bookings/upcoming";
        }
    }
}
