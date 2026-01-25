package com.chefsystem.service;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.entity.AvailabilityStatus;
import com.chefsystem.entity.ChefAccount;
import com.chefsystem.repository.ChefAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChefDashboardService {

    private final BookingRepository bookingRepository;
    private final ChefAccountRepository chefAccountRepository;
    private final NotificationService notificationService;

    public List<Booking> getUpcomingBookings(String email) {
        return bookingRepository.findByChef_EmailAndStatusIn(
                email,
                Arrays.asList(BookingStatus.PENDING, BookingStatus.ACCEPTED),
                Sort.by(Sort.Direction.ASC, "bookingDate", "startTime"));
    }

    public List<Booking> getPastBookings(String email) {
        return bookingRepository.findByChef_EmailAndStatusIn(
                email,
                Arrays.asList(BookingStatus.COMPLETED, BookingStatus.CANCELLED, BookingStatus.REJECTED),
                Sort.by(Sort.Direction.DESC, "bookingDate", "startTime"));
    }

    public Map<String, BigDecimal> getEarningsSummary(String email) {
        // This would normally call a specialized repository or service
        Map<String, BigDecimal> summary = new HashMap<>();
        // For now, returning zeros - would need calculation logic based on Transaction
        // or Booking
        summary.put("totalRevenue", BigDecimal.ZERO);
        summary.put("pending", BigDecimal.ZERO);
        summary.put("withdrawable", BigDecimal.ZERO);
        return summary;
    }

    @Transactional
    public void toggleAvailability(String email, AvailabilityStatus status) {
        ChefAccount chef = chefAccountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found"));
        chef.setAvailabilityStatus(status);
        chefAccountRepository.save(chef);
    }

    private final com.chefsystem.admin.service.PaymentService paymentService;

    @Transactional
    public void updateBookingStatus(Long bookingId, BookingStatus status, String chefEmail) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // Security check
        if (booking.getChef() == null || !booking.getChef().getEmail().equals(chefEmail)) {
            throw new RuntimeException("Unauthorized Access to Booking");
        }

        // FR-6.1.2 Escrow logic: If rejected/cancelled, refund if paid
        if (status == BookingStatus.REJECTED || status == BookingStatus.CANCELLED) {
            paymentService.processRefund(booking, booking.getTotalAmount(), "Chef " + status);
        }

        booking.setStatus(status);
        bookingRepository.save(booking);

        // Prepare Notification Data
        String chefTitle = "Booking Status Updated";
        String chefMessage = "Booking #" + bookingId + " status changed to " + status;
        String custTitle = "Booking Status Update";
        String custMessage = "Your booking with Chef " + booking.getChef().getFullName() + " is now " + status;

        com.chefsystem.entity.NotificationType type = com.chefsystem.entity.NotificationType.SYSTEM_ALERT;

        if (status == BookingStatus.ACCEPTED) {
            chefTitle = "Booking Accepted";
            chefMessage = "You have accepted booking #" + bookingId + ". Please prepare for the service.";

            custTitle = "Booking Confirmed!";
            custMessage = "Great news! Chef " + booking.getChef().getFullName() + " has accepted your booking request.";
            type = com.chefsystem.entity.NotificationType.BOOKING_ACCEPTED;

        } else if (status == BookingStatus.IN_PROGRESS) {
            chefTitle = "Service Started";
            chefMessage = "You have started the service for booking #" + bookingId + ".";

            custTitle = "Chef is active";
            custMessage = "The service for your booking has officially started.";

        } else if (status == BookingStatus.COMPLETED) {
            chefTitle = "Service Completed";
            chefMessage = "Great job! You have completed booking #" + bookingId + ".";

            custTitle = "Service Completed";
            custMessage = "Your booking with Chef " + booking.getChef().getFullName()
                    + " is marked as completed. Please leave a review!";

        } else if (status == BookingStatus.CANCELLED || status == BookingStatus.REJECTED) {
            chefTitle = "Booking " + status;
            chefMessage = "You have marked booking #" + bookingId + " as " + status + ".";

            custTitle = "Booking " + status;
            custMessage = "Your booking with Chef " + booking.getChef().getFullName() + " has been " + status + ".";
            type = com.chefsystem.entity.NotificationType.BOOKING_REJECTED;
        }

        try {
            // Notify Chef
            notificationService.sendNotification(chefEmail, type, chefTitle, chefMessage, "/chef/booking/" + bookingId);

            // Notify Customer
            if (booking.getCustomer() != null && booking.getCustomer().getEmail() != null) {
                notificationService.sendNotification(booking.getCustomer().getEmail(), type, custTitle, custMessage,
                        "/customer/bookings");
            }
        } catch (Exception e) {
            System.err.println("Failed to send notification: " + e.getMessage());
        }
    }

    public ChefAccount getChefProfile(String email) {
        return chefAccountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found"));
    }
}
