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

    // FR-5.1.13 Manual Booking Override
    @Override
    public void updateBooking(Long id, BookingStatus status, Long chefId, LocalDateTime scheduledDate) {
        Booking booking = getBookingById(id);
        StringBuilder changes = new StringBuilder();

        if (status != null && booking.getStatus() != status) {
            changes.append("Status: ").append(booking.getStatus()).append(" -> ").append(status).append("; ");
            booking.setStatus(status);
        }

        // Note: Changing Chef or Date is complex due to availability. Only updating
        // status for now in this migration catch-up.
        if (scheduledDate != null && scheduledDate.toLocalDate() != null
                && !scheduledDate.toLocalDate().equals(booking.getBookingDate())) {
            changes.append("Date: ").append(booking.getBookingDate()).append(" -> ").append(scheduledDate.toLocalDate())
                    .append("; ");
            booking.setBookingDate(scheduledDate.toLocalDate());
            if (scheduledDate.toLocalTime() != null) {
                booking.setStartTime(scheduledDate.toLocalTime());
            }
        }

        bookingRepository.save(booking);
        logAction(booking, "OVERRIDE", "Admin manually updated booking. " + changes.toString());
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

        logAction(booking, "REFUND", "Processed refund. Amount: " + amount + ", Full: " + fullRefund);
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
