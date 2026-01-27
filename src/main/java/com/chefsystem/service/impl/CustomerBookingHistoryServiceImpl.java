package com.chefsystem.service.impl;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.service.CustomerBookingHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerBookingHistoryServiceImpl implements CustomerBookingHistoryService {

    private final BookingRepository bookingRepository;
    private final com.chefsystem.admin.service.PaymentService paymentService;
    private final com.chefsystem.repository.ChefAvailabilitySlotRepository availabilitySlotRepository;

    // FR-8.1.1 & FR-8.1.2: Display upcoming bookings with details
    @Override
    public List<Booking> getUpcomingBookings(Long customerId) {
        // Upcoming = PENDING, ACCEPTED, IN_PROGRESS
        return bookingRepository.findByCustomer_IdAndStatusInOrderByBookingDateAscStartTimeAsc(
                customerId,
                Arrays.asList(BookingStatus.PENDING, BookingStatus.ACCEPTED, BookingStatus.IN_PROGRESS));
    }

    // FR-8.2.1 & FR-8.2.2: Display past bookings (completed, cancelled, rejected)
    @Override
    public List<Booking> getPastBookings(Long customerId) {
        return bookingRepository.findByCustomer_IdAndStatusInOrderByBookingDateDescStartTimeDesc(
                customerId,
                Arrays.asList(BookingStatus.COMPLETED, BookingStatus.CANCELLED, BookingStatus.REJECTED));
    }

    @Override
    public List<Booking> getAllBookings(Long customerId) {
        // Return everything for "Recent History" tab
        return bookingRepository.findByCustomerIdAndStatusNotIn(customerId, java.util.Collections.emptyList());
    }

    // FR-8.1.3, FR-8.1.4, FR-8.1.5, FR-8.1.6: Cancel booking with rules
    @Override
    @Transactional
    public void cancelBooking(Long bookingId, Long customerId, String reason) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // Security check
        if (!booking.getCustomer().getId().equals(customerId)) {
            throw new RuntimeException("Unauthorized: This booking belongs to another customer.");
        }

        // FR-8.1.4: Enforce cancellation rules
        if (!isCancellationAllowed(bookingId)) {
            throw new RuntimeException(
                    "Cancellation not allowed. Booking must be at least 24 hours away and in PENDING or ACCEPTED status.");
        }

        // FR-8.1.5: Update status to CANCELLED
        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        // RELEASE SLOTS (Free up chef's time)
        List<com.chefsystem.entity.ChefAvailabilitySlot> slots = availabilitySlotRepository.findByBookingId(bookingId);
        for (com.chefsystem.entity.ChefAvailabilitySlot slot : slots) {
            slot.setBooked(false);
            slot.setBookingId(null);
            availabilitySlotRepository.save(slot);
        }

        // Process refund if payment was made
        paymentService.processRefund(booking, booking.getTotalAmount(),
                reason != null ? reason : "Customer cancellation");

        // FR-8.1.6: Notification handled by PaymentService refund logic
        System.out.println("Booking #" + bookingId + " cancelled by customer. Refund initiated.");
    }

    @Override
    public boolean isCancellationAllowed(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null) {
            return false;
        }

        // Only PENDING or ACCEPTED bookings can be cancelled
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.ACCEPTED) {
            return false;
        }

        // Must be at least 24 hours before the booking
        LocalDateTime bookingDateTime = LocalDateTime.of(booking.getBookingDate(), booking.getStartTime());
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cancellationDeadline = bookingDateTime.minusHours(24);

        return now.isBefore(cancellationDeadline);
    }

    @Override
    public Booking getBooking(Long bookingId, Long customerId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (!booking.getCustomer().getId().equals(customerId)) {
            throw new RuntimeException("Unauthorized Access");
        }

        return booking;
    }
}
