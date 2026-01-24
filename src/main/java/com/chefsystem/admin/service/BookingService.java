package com.chefsystem.admin.service;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.admin.entity.BookingAuditLog;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface BookingService {
    List<Booking> getAllBookings(BookingStatus status, Long chefId, Long userId, LocalDate date);

    Booking getBookingById(Long id);

    void updateBooking(Long id, BookingStatus status, Long chefId, LocalDateTime scheduledDate);

    void forceCancelBooking(Long id, String reason);

    void processRefund(Long id, boolean fullRefund, double amount);

    List<BookingAuditLog> getAuditLogs(Long bookingId);
}
