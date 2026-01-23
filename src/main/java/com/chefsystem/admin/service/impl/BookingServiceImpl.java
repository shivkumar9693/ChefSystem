package com.chefsystem.admin.service.impl;

import com.chefsystem.admin.entity.*;
import com.chefsystem.admin.repository.BookingAuditLogRepository;
import com.chefsystem.admin.repository.BookingRepository;
import com.chefsystem.admin.repository.ChefRepository;
import com.chefsystem.admin.service.BookingService;
import com.chefsystem.exception.NotFoundException;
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

    @Autowired
    private ChefRepository chefRepository;

    // FR-5.1.1 & FR-5.1.3 - FR-5.1.6
    @Override
    public List<Booking> getAllBookings(Booking.BookingStatus status, Long chefId, Long userId, LocalDate date) {
        return bookingRepository.findAll((Specification<Booking>) (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null)
                predicates.add(cb.equal(root.get("status"), status));

            // Fix for dual chef entities (Legacy vs New Module)
            if (chefId != null) {
                // Try to match either legacy chef ID or new chef account ID if they were linked
                // (complex)
                // For now, let's just safe guard the legacy path
                predicates.add(cb.equal(root.get("chef").get("id"), chefId));
            }

            if (userId != null)
                predicates.add(cb.equal(root.get("customer").get("id"), userId));
            if (date != null) {
                LocalDateTime startOfDay = date.atStartOfDay();
                LocalDateTime endOfDay = date.atTime(23, 59, 59);
                predicates.add(cb.between(root.get("scheduledDate"), startOfDay, endOfDay));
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
    public void updateBooking(Long id, Booking.BookingStatus status, Long chefId, LocalDateTime scheduledDate) {
        Booking booking = getBookingById(id);
        StringBuilder changes = new StringBuilder();

        if (status != null && booking.getStatus() != status) {
            changes.append("Status: ").append(booking.getStatus()).append(" -> ").append(status).append("; ");
            booking.setStatus(status);
        }
        if (chefId != null && !booking.getChef().getId().equals(chefId)) {
            Chef newChef = chefRepository.findById(chefId)
                    .orElseThrow(() -> new NotFoundException("Chef not found"));
            changes.append("Chef: ").append(booking.getChef().getUser().getFullName()).append(" -> ")
                    .append(newChef.getUser().getFullName()).append("; ");
            booking.setChef(newChef);
        }
        if (scheduledDate != null && !scheduledDate.equals(booking.getScheduledDate())) {
            changes.append("Date: ").append(booking.getScheduledDate()).append(" -> ").append(scheduledDate)
                    .append("; ");
            booking.setScheduledDate(scheduledDate);
        }

        bookingRepository.save(booking);
        logAction(booking, "OVERRIDE", "Admin manually updated booking. " + changes.toString());
        // Notify Users (Placeholder)
    }

    // FR-5.1.14 Force Cancel
    @Override
    public void forceCancelBooking(Long id, String reason) {
        Booking booking = getBookingById(id);
        if (booking.getStatus() == Booking.BookingStatus.CANCELLED)
            return;

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        // FR-5.1.15 Refund Logic (Simplified)
        // Check if payment exists and trigger refund...

        logAction(booking, "FORCE_CANCEL", "Reason: " + reason);
    }

    // FR-5.1.16 Partial Refund
    @Override
    public void processRefund(Long id, boolean fullRefund, double amount) {
        Booking booking = getBookingById(id);
        // Integrate with Razorpay refund API here.
        // PaymentService.refund(booking, amount);

        // If full refund, update status
        if (fullRefund) {
            booking.setStatus(Booking.BookingStatus.REFUNDED);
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
        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof AdminUserDetails) {
                log.setAdminEmail(((AdminUserDetails) principal).getUsername());
            }
        } catch (Exception e) {
        }
        auditLogRepository.save(log);
    }
}
