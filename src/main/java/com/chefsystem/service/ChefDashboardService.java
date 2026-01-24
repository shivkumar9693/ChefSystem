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

        // Send Notification
        String title = "Booking Status Updated";
        String message = "Booking #" + bookingId + " status changed to " + status;
        com.chefsystem.entity.NotificationType type = com.chefsystem.entity.NotificationType.SYSTEM_ALERT;

        if (status == BookingStatus.ACCEPTED) {
            title = "Booking Accepted";
            message = "You have accepted booking #" + bookingId + ". Please prepare for the service.";
            type = com.chefsystem.entity.NotificationType.BOOKING_ACCEPTED;
        } else if (status == BookingStatus.IN_PROGRESS) {
            title = "Service Started";
            message = "You have started the service for booking #" + bookingId + ".";
            type = com.chefsystem.entity.NotificationType.SYSTEM_ALERT;
        } else if (status == BookingStatus.COMPLETED) {
            title = "Service Completed";
            message = "Great job! You have completed booking #" + bookingId + ".";
            type = com.chefsystem.entity.NotificationType.SYSTEM_ALERT;
        } else if (status == BookingStatus.CANCELLED || status == BookingStatus.REJECTED) {
            title = "Booking " + status;
            message = "You have marked booking #" + bookingId + " as " + status + ".";
            type = com.chefsystem.entity.NotificationType.BOOKING_REJECTED;
        }

        notificationService.sendNotification(chefEmail, type, title, message, "/chef/booking/" + bookingId);
    }

    public ChefAccount getChefProfile(String email) {
        return chefAccountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found"));
    }
}
