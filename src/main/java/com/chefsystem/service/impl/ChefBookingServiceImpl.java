package com.chefsystem.service.impl;

import com.chefsystem.admin.entity.Booking;
import com.chefsystem.admin.repository.BookingRepository;
import com.chefsystem.entity.Invoice;
import com.chefsystem.repository.InvoiceRepository;
import com.chefsystem.service.ChefBookingService;
import com.chefsystem.service.ChefAvailabilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChefBookingServiceImpl implements ChefBookingService {

    private final BookingRepository bookingRepository;
    private final InvoiceRepository invoiceRepository;
    private final ChefAvailabilityService availabilityService;

    // TODO: Inject NotificationService when explicitly available

    @Override
    @Transactional
    public void updateBookingStatus(Long bookingId, Booking.BookingStatus status, String chefEmail) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (!booking.getChefAccount().getEmail().equals(chefEmail)) {
            throw new SecurityException("Not authorized to manage this booking");
        }

        booking.setStatus(status);
        bookingRepository.save(booking);

        // 5.1.3 Notification Trigger (Stub)
        sendNotification(booking.getCustomer().getId(), "Your booking status is now " + status);
    }

    @Override
    @Transactional
    public void acceptBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        if (booking.getStatus() != Booking.BookingStatus.PENDING) {
            throw new IllegalStateException("Booking must be PENDING to accept.");
        }

        booking.setStatus(Booking.BookingStatus.ACCEPTED);
        bookingRepository.save(booking);

        // 4.3.1 Auto Busy
        availabilityService.blockSlotForBooking(bookingId);

        // 5.1.3 Notification
        sendNotification(booking.getCustomer().getId(),
                "Booking ACCEPTED by Chef " + booking.getChefAccount().getFullName());
    }

    @Override
    @Transactional
    public void rejectBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        // Validation logic...
        booking.setStatus(Booking.BookingStatus.CANCELLED); // Using CANCELLED as REJECTED equivalent
        bookingRepository.save(booking);

        // 5.1.3 Notification
        sendNotification(booking.getCustomer().getId(), "Booking REJECTED/CANCELLED by Chef.");
    }

    @Override
    @Transactional
    public void startService(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        if (booking.getStatus() != Booking.BookingStatus.ACCEPTED
                && booking.getStatus() != Booking.BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Booking not ready to start.");
        }

        booking.setStatus(Booking.BookingStatus.IN_PROGRESS);
        booking.setServiceStartTime(LocalDateTime.now());
        bookingRepository.save(booking);
    }

    @Override
    @Transactional
    public void completeService(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        if (booking.getStatus() != Booking.BookingStatus.IN_PROGRESS) {
            throw new IllegalStateException("Booking must be IN_PROGRESS to complete.");
        }

        booking.setStatus(Booking.BookingStatus.COMPLETED);
        booking.setServiceEndTime(LocalDateTime.now());
        bookingRepository.save(booking);

        // 5.4.2 Generate Invoice
        generateInvoice(bookingId);
    }

    @Override
    @Transactional
    public Invoice generateInvoice(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();

        // Simple logic: Base + 18% Tax (Example)
        BigDecimal base = booking.getAmount();
        BigDecimal tax = base.multiply(new BigDecimal("0.18"));
        BigDecimal total = base.add(tax);

        Invoice invoice = new Invoice();
        invoice.setBooking(booking);
        invoice.setInvoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        invoice.setIssueDate(LocalDateTime.now());
        invoice.setBaseAmount(base);
        invoice.setTaxAmount(tax);
        invoice.setPlatformFee(BigDecimal.ZERO); // Or calculated from commission
        invoice.setTotalAmount(total);
        invoice.setStatus(Invoice.InvoiceStatus.ISSUED);

        return invoiceRepository.save(invoice);
    }

    @Override
    public Invoice getInvoice(Long bookingId) {
        return invoiceRepository.findByBookingId(bookingId)
                .orElse(null);
    }

    @Override
    public Booking getBookingDetails(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));
    }

    private void sendNotification(Long userId, String message) {
        // Implementation omitted: Call NotificationService here
        System.out.println("NOTIFICATION to User " + userId + ": " + message);
    }
}
