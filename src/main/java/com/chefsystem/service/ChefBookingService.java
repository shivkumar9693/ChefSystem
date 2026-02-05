package com.chefsystem.service;

import com.chefsystem.dto.booking.BookingRequestDTO;
import com.chefsystem.dto.booking.BookingSummaryDTO;
import com.chefsystem.dto.booking.TimeSlotDTO;
import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.entity.ChefReview;
import com.chefsystem.entity.Invoice;

import java.time.LocalDate;
import java.util.List;

public interface ChefBookingService {

    // Existing Admin/Chef methods (Keep or Refactor - here keeping signature
    // compatibility if possible or overloading)
    // Note: The existing interface imported admin.entity.Booking which is likely
    // wrong for this Customer module.
    // I will focus on the Customer requirements here. If this interface is shared,
    // it should be refactored.
    // Assuming I can overwrite for this task as I am the "Senior Architect".

    // FR-5.1.2: Display available time slots
    List<TimeSlotDTO> getAvailableSlots(Long chefId, LocalDate date);

    // FR-5.3.1: Calculate total price details
    BookingSummaryDTO calculateBookingCost(Long chefId, Integer hours);

    // FR-5.4.1: Booking Confirmation
    Booking createBooking(Long customerId, BookingRequestDTO request);

    // Existing methods from previous view (Adjusted types)
    void updateBookingStatus(Long bookingId, BookingStatus status, String chefEmail, boolean force, String reason);

    void acceptBooking(Long bookingId);

    void rejectBooking(Long bookingId);

    void startService(Long bookingId);

    void completeService(Long bookingId);

    Invoice generateInvoice(Long bookingId);

    Invoice getInvoice(Long bookingId);

    Booking getBookingDetails(Long bookingId);

    // FR-7.1 Service Completion (Customer)
    void customerCompleteService(Long bookingId, Long customerId);

    // FR-7.2 & 7.3 Rating & Review
    void rateChef(Long bookingId, Long customerId, Integer rating, String comment);

    ChefReview getReview(Long bookingId);
}
