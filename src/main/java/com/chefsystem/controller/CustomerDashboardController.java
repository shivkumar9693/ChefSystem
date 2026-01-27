package com.chefsystem.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/customer")
@lombok.RequiredArgsConstructor
public class CustomerDashboardController {

    private final com.chefsystem.repository.BookingRepository bookingRepository;
    private final com.chefsystem.admin.repository.PaymentRepository paymentRepository;
    private final com.chefsystem.admin.service.ContentService contentService;

    @GetMapping("/dashboard")
    public String dashboard(
            @org.springframework.security.core.annotation.AuthenticationPrincipal com.chefsystem.security.CustomerUserDetails userDetails,
            org.springframework.ui.Model model) {
        if (userDetails != null) {
            Long customerId = userDetails.getCustomer().getId();
            model.addAttribute("user", userDetails.getCustomer());

            // Only show active/recent bookings on dashboard (Exclude Finalized Statuses)
            java.util.List<com.chefsystem.entity.BookingStatus> excludedStatuses = java.util.Arrays.asList(
                    com.chefsystem.entity.BookingStatus.COMPLETED,
                    com.chefsystem.entity.BookingStatus.CANCELLED,
                    com.chefsystem.entity.BookingStatus.REJECTED);
            model.addAttribute("recentBookings",
                    bookingRepository.findByCustomerIdAndStatusNotIn(customerId, excludedStatuses));

            model.addAttribute("payments", paymentRepository.findByCustomerId(customerId));
            model.addAttribute("banners", contentService.getActiveBanners());
        }
        return "customer/dashboard";
    }

    @GetMapping("/payments")
    public String payments(
            @org.springframework.security.core.annotation.AuthenticationPrincipal com.chefsystem.security.CustomerUserDetails userDetails,
            org.springframework.ui.Model model) {
        if (userDetails != null) {
            model.addAttribute("user", userDetails.getCustomer());
            model.addAttribute("payments", paymentRepository.findByCustomerId(userDetails.getCustomer().getId()));
        }
        return "customer/payments";
    }
}
