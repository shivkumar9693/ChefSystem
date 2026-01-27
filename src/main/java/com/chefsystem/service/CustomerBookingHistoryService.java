package com.chefsystem.service;

import com.chefsystem.entity.Booking;
import java.util.List;

public interface CustomerBookingHistoryService {

    // FR-8.1: Upcoming Bookings
    List<Booking> getUpcomingBookings(Long customerId);

    // FR-8.2: Past Bookings
    List<Booking> getPastBookings(Long customerId);

    // Get all bookings (Recent history)
    List<Booking> getAllBookings(Long customerId);

    // FR-8.1.3: Cancel Booking
    void cancelBooking(Long bookingId, Long customerId, String reason);

    // FR-8.1.4: Check if cancellation is allowed
    boolean isCancellationAllowed(Long bookingId);

    // Get specific booking details
    Booking getBooking(Long bookingId, Long customerId);
}
