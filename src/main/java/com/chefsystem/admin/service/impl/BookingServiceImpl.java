package com.chefsystem.admin.service.impl;

import com.chefsystem.admin.entity.BookingAuditLog;
import com.chefsystem.admin.repository.BookingAuditLogRepository;
import com.chefsystem.admin.service.BookingService;
import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.exception.NotFoundException;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.security.AdminUserDetails;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class BookingServiceImpl implements BookingService {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingAuditLogRepository auditLogRepository;

    // FR-5.1.1 & FR-5.1.3 - FR-5.1.6
    @Override
    public List<Booking> getAllBookings(BookingStatus status, Long chefId, Long userId, LocalDate date) {
        return bookingRepository.findAll((Specification<Booking>) (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null)
                predicates.add(cb.equal(root.get("status"), status));

            if (chefId != null) {
                predicates.add(cb.equal(root.get("chef").get("id"), chefId));
            }

            if (userId != null)
                predicates.add(cb.equal(root.get("customer").get("id"), userId));

            if (date != null) {
                predicates.add(cb.equal(root.get("bookingDate"), date));
            }
            // Sort by Created At Desc
            query.orderBy(cb.desc(root.get("createdAt")));
            return cb.and(predicates.toArray(new Predicate[0]));
        });
    }

    // FR-5.1.2
    @Override
    public Booking getBookingById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Booking not found with id: " + id));
    }

    @Autowired
    private com.chefsystem.service.NotificationService notificationService;

    // FR-5.1.13 Manual Booking Override
    @Override
    public void updateBooking(Long id, BookingStatus status, Long chefId, LocalDateTime scheduledDate) {
        Booking booking = getBookingById(id);
        StringBuilder changes = new StringBuilder();
        boolean isUpdated = false;

        if (status != null && booking.getStatus() != status) {
            changes.append("Status changed from ").append(booking.getStatus()).append(" to ").append(status)
                    .append(". ");
            booking.setStatus(status);
            isUpdated = true;
        }

        // Note: Changing Chef or Date is complex due to availability. Only updating
        // status for now in this migration catch-up.
        if (scheduledDate != null && scheduledDate.toLocalDate() != null
                && !scheduledDate.toLocalDate().equals(booking.getBookingDate())) {
            changes.append("Date rescheduled from ").append(booking.getBookingDate()).append(" to ")
                    .append(scheduledDate.toLocalDate())
                    .append(". ");
            booking.setBookingDate(scheduledDate.toLocalDate());
            if (scheduledDate.toLocalTime() != null) {
                booking.setStartTime(scheduledDate.toLocalTime());
            }
            isUpdated = true;
        }

        if (isUpdated) {
            bookingRepository.save(booking);
            String changeDetails = changes.toString();
            logAction(booking, "OVERRIDE", "Admin manually updated booking. " + changeDetails);

            String chefInfo = booking.getChef() != null ? " with Chef " + booking.getChef().getFullName() : "";
            // Notify Customer
            notificationService.sendNotification(
                    booking.getCustomer().getEmail(),
                    com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                    "Booking Updated by Admin",
                    "Your booking" + chefInfo + " has been updated by an administrator. " + changeDetails,
                    "/customer/bookings" // Assuming this link exists
            );

            // Notify Chef (if assigned)
            if (booking.getChef() != null) {
                notificationService.sendNotification(
                        booking.getChef().getEmail(),
                        com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                        "Booking Updated by Admin",
                        "The booking with " + booking.getCustomer().getFullName()
                                + " has been updated by an administrator. " + changeDetails,
                        "/chef/bookings" // Assuming this link exists
                );
            }
        }
    }

    // FR-5.1.14 Force Cancel
    @Override
    public void forceCancelBooking(Long id, String reason) {
        Booking booking = getBookingById(id);
        if (booking.getStatus() == BookingStatus.CANCELLED)
            return;

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setRejectionReason(reason);
        bookingRepository.save(booking);

        logAction(booking, "FORCE_CANCEL", "Reason: " + reason);

        String chefNameAttr = booking.getChef() != null ? " with Chef " + booking.getChef().getFullName() : "";
        // Notify Customer
        notificationService.sendNotification(
                booking.getCustomer().getEmail(),
                com.chefsystem.entity.NotificationType.BOOKING_REJECTED,
                "Booking Cancelled by Admin",
                "Your booking" + chefNameAttr + " was cancelled by an administrator. Reason: " + reason,
                "/customer/bookings");

        // Notify Chef
        if (booking.getChef() != null) {
            notificationService.sendNotification(
                    booking.getChef().getEmail(),
                    com.chefsystem.entity.NotificationType.BOOKING_REJECTED,
                    "Booking Cancelled by Admin",
                    "The booking with " + booking.getCustomer().getFullName()
                            + " was cancelled by an administrator. Reason: " + reason,
                    "/chef/bookings");
        }
    }

    // FR-5.1.16 Partial Refund
    @Override
    public void processRefund(Long id, boolean fullRefund, double amount) {
        Booking booking = getBookingById(id);

        // If full refund, update status
        if (fullRefund) {
            booking.setStatus(BookingStatus.CANCELLED);
            bookingRepository.save(booking);
        }

        String details = "Amount: " + amount + ", Type: " + (fullRefund ? "Full" : "Partial");
        logAction(booking, "REFUND", "Processed refund. " + details);

        String chefRef = booking.getChef() != null ? " with Chef " + booking.getChef().getFullName() : "";
        // Notify Customer
        notificationService.sendNotification(
                booking.getCustomer().getEmail(),
                com.chefsystem.entity.NotificationType.PAYMENT_RECEIVED, // Re-using payment type or alert
                "Refund Processed",
                "A refund has been processed for your booking" + chefRef + ". " + details,
                "/customer/bookings"); // Notify Chef (Informational)
        if (booking.getChef() != null) {
            notificationService.sendNotification(
                    booking.getChef().getEmail(),
                    com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                    "Refund Processed for Booking",
                    "A refund was processed for the booking. " + details,
                    "/chef/bookings");
        }
    }

    @Override
    public List<BookingAuditLog> getAuditLogs(Long bookingId) {
        return auditLogRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
    }

    private void logAction(Booking booking, String action, String details) {
        BookingAuditLog log = new BookingAuditLog();
        log.setBooking(booking);
        log.setAction(action);
        log.setDetails(details);

        // Get Current Admin
        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof AdminUserDetails) {
                log.setAdminEmail(((AdminUserDetails) principal).getUsername());
            }
        } catch (Exception e) {
            log.setAdminEmail("SYSTEM");
        }

        auditLogRepository.save(log);
    }
}
