package com.chefsystem.service;

import com.chefsystem.admin.entity.Booking;
import com.chefsystem.entity.Invoice;

public interface ChefBookingService {

    void updateBookingStatus(Long bookingId, Booking.BookingStatus status, String chefEmail);

    // 5.1.1, 5.1.2: Actions
    void acceptBooking(Long bookingId);

    void rejectBooking(Long bookingId);

    // 5.3.1, 5.4.1: Service Workflow
    void startService(Long bookingId);

    void completeService(Long bookingId);

    // 5.4.2: Invoice
    Invoice generateInvoice(Long bookingId);

    Invoice getInvoice(Long bookingId);

    // 5.2.1: Details
    Booking getBookingDetails(Long bookingId);
}
