package com.chefsystem.service.impl;

import com.chefsystem.dto.booking.BookingRequestDTO;
import com.chefsystem.dto.booking.BookingSummaryDTO;
import com.chefsystem.dto.booking.TimeSlotDTO;
import com.chefsystem.admin.entity.BookingAuditLog;
import com.chefsystem.admin.repository.BookingAuditLogRepository;
import com.chefsystem.entity.*;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.CustomerRepository;
import com.chefsystem.service.ChefBookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChefBookingServiceImpl implements ChefBookingService {

    private final BookingRepository bookingRepository;
    private final ChefAccountRepository chefAccountRepository;
    private final CustomerRepository customerRepository;
    private final com.chefsystem.repository.ChefReviewRepository chefReviewRepository;
    private final com.chefsystem.admin.repository.ReviewRepository adminReviewRepository;
    private final com.chefsystem.admin.repository.UserRepository adminUserRepository;
    private final com.chefsystem.admin.repository.ChefRepository adminChefRepository;
    private final com.chefsystem.repository.ChefTransactionRepository chefTransactionRepository;
    private final com.chefsystem.service.NotificationService notificationService;
    private final BookingAuditLogRepository auditLogRepository;
    private final com.chefsystem.repository.ChefAvailabilitySlotRepository availabilitySlotRepository;

    private static final BigDecimal SERVICE_FEE_PERCENTAGE = new BigDecimal("0.05"); // 5%
    private static final BigDecimal TAX_PERCENTAGE = new BigDecimal("0.10"); // 10%

    @Override
    public List<TimeSlotDTO> getAvailableSlots(Long chefId, LocalDate date) {
        // FR-5.1.2: Display available time slots
        // Simplified Logic: Assume 9 AM to 9 PM is standard availability unless
        // availability slots table is used.
        // For this task, checking conflicts with existing bookings.

        List<TimeSlotDTO> slots = new ArrayList<>();
        LocalTime start = LocalTime.of(9, 0);
        LocalTime end = LocalTime.of(21, 0);

        List<Booking> activeBookings = bookingRepository.findActiveBookingsByChefAndDate(
                chefId, date, List.of(BookingStatus.PENDING, BookingStatus.ACCEPTED));

        // Generate hourly slots
        while (start.plusHours(1).isBefore(end) || start.plusHours(1).equals(end)) {
            LocalTime slotEnd = start.plusHours(1);
            boolean isBooked = checkOverlap(start, slotEnd, activeBookings);
            // Also check if date+time is in past
            if (date.equals(LocalDate.now()) && start.isBefore(LocalTime.now())) {
                isBooked = true;
            }

            slots.add(new TimeSlotDTO(start, slotEnd, !isBooked));
            start = start.plusHours(1);
        }

        return slots;
    }

    private boolean checkOverlap(LocalTime start, LocalTime end, List<Booking> bookings) {
        for (Booking b : bookings) {
            // Overlap logic: (StartA < EndB) and (EndA > StartB)
            if (start.isBefore(b.getEndTime()) && end.isAfter(b.getStartTime())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public BookingSummaryDTO calculateBookingCost(Long chefId, Integer hours) {
        ChefAccount chef = chefAccountRepository.findById(chefId)
                .orElseThrow(() -> new RuntimeException("Chef not found"));

        BigDecimal rate = chef.getHourlyRate() != null ? chef.getHourlyRate() : BigDecimal.ZERO;
        BigDecimal subTotal = rate.multiply(new BigDecimal(hours));
        BigDecimal serviceFee = subTotal.multiply(SERVICE_FEE_PERCENTAGE);
        BigDecimal tax = subTotal.multiply(TAX_PERCENTAGE);
        BigDecimal total = subTotal.add(serviceFee).add(tax);

        BookingSummaryDTO summary = new BookingSummaryDTO();
        summary.setHourlyRate(rate);
        summary.setHours(hours);
        summary.setSubTotal(subTotal);
        summary.setServiceFee(serviceFee);
        summary.setTax(tax);
        summary.setTotalAmount(total);
        summary.setCurrency("USD");

        return summary;
    }

    @Override
    @Transactional
    public Booking createBooking(Long customerId, BookingRequestDTO request) {
        if (customerId == null) {
            throw new IllegalArgumentException("Customer ID cannot be null");
        }
        if (request.getChefId() == null) {
            throw new IllegalArgumentException("Chef ID cannot be null");
        }
        ChefAccount chef = chefAccountRepository.findById(request.getChefId())
                .orElseThrow(() -> new RuntimeException("Chef not found"));
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        // Double check availability (FR-5.1.4)
        List<Booking> conflicts = bookingRepository.findActiveBookingsByChefAndDate(
                chef.getId(), request.getDate(), List.of(BookingStatus.PENDING, BookingStatus.ACCEPTED));

        LocalTime endTime = request.getStartTime().plusHours(request.getHours());
        if (checkOverlap(request.getStartTime(), endTime, conflicts)) {
            throw new RuntimeException("Selected slot is no longer available.");
        }

        BookingSummaryDTO cost = calculateBookingCost(chef.getId(), request.getHours());

        Booking booking = new Booking();
        booking.setChef(chef);
        booking.setCustomer(customer);
        booking.setBookingDate(request.getDate());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(endTime);
        booking.setDurationHours(request.getHours());
        booking.setHourlyRate(cost.getHourlyRate());
        booking.setServiceFee(cost.getServiceFee());
        booking.setTaxAmount(cost.getTax());
        booking.setTotalAmount(cost.getTotalAmount());
        booking.setSpecialRequests(request.getSpecialRequests());
        booking.setStatus(BookingStatus.PENDING); // FR-5.4.3

        // Save booking first to get ID
        Booking savedBooking = bookingRepository.save(booking);

        // LOCK SLOTS (FR-5.1.4 & Slot management)
        List<ChefAvailabilitySlot> slots = availabilitySlotRepository.findOverlappingSlots(
                chef.getId(), savedBooking.getBookingDate(), savedBooking.getStartTime(), savedBooking.getEndTime());

        for (ChefAvailabilitySlot slot : slots) {
            slot.setBooked(true);
            slot.setBookingId(savedBooking.getId());
            availabilitySlotRepository.save(slot);
        }

        // --- AUDIT LOG ---

        // Update customer's profile location if provided during booking
        if (request.getLatitude() != null && request.getLongitude() != null) {
            customer.setLatitude(request.getLatitude());
            customer.setLongitude(request.getLongitude());
            customerRepository.save(customer);
        }

        logAudit(savedBooking, "CREATED", "Booking created by customer: " + customer.getFullName());

        // Notify Chef about new booking
        try {
            String chefEmail = chef.getEmail();
            String title = "New Booking Request";
            String message = String.format("You have a new booking request from %s for %s at %s. Total: ₹%s",
                    customer.getFullName(), request.getDate(), request.getStartTime(), cost.getTotalAmount());

            notificationService.sendNotification(chefEmail,
                    com.chefsystem.entity.NotificationType.BOOKING_REQUEST,
                    title,
                    message,
                    "/chef/booking/" + savedBooking.getId());
        } catch (Exception e) {
            System.err.println("Failed to notify chef: " + e.getMessage());
        }

        return savedBooking;
    }

    private final com.chefsystem.admin.service.PaymentService paymentService;

    @Override
    @Transactional
    public void updateBookingStatus(Long bookingId, BookingStatus status, String chefEmail, boolean force,
            String reason) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // Security check: Ensure chef owns this booking
        if (booking.getChef() == null || !booking.getChef().getEmail().equals(chefEmail)) {
            throw new RuntimeException("Unauthorized Access to Booking");
        }

        // Restriction: Only Verified Chefs can manage bookings
        if (booking.getChef().getAccountStatus() != com.chefsystem.entity.ChefStatus.APPROVED) {
            throw new RuntimeException(
                    "Your account is not verified by admin. You cannot accept or reject orders yet.");
        }

        // FR-6.1.2 Escrow logic: If rejected/cancelled, refund if paid
        if (status == BookingStatus.REJECTED || status == BookingStatus.CANCELLED) {
            paymentService.processRefund(booking, booking.getTotalAmount(), "Chef " + status);

            // RELEASE SLOTS (Free up chef's time)
            List<ChefAvailabilitySlot> slots = availabilitySlotRepository.findByBookingId(bookingId);
            for (ChefAvailabilitySlot slot : slots) {
                slot.setBooked(false);
                slot.setBookingId(null);
                availabilitySlotRepository.save(slot);
            }
        }

        // If chef tries to mark as COMPLETED, we set it to SERVICE_DONE
        // until the customer confirms it.
        BookingStatus targetStatus = (status == BookingStatus.COMPLETED) ? BookingStatus.SERVICE_DONE : status;

        // Prepare Notification Data
        String chefTitle = "Booking Status Updated";
        String chefMessage = "Booking #" + bookingId + " status changed to " + status;
        String custTitle = "Booking Status Update";
        String custMessage = "Your booking with Chef " + booking.getChef().getFullName() + " is now " + status;

        com.chefsystem.entity.NotificationType type = com.chefsystem.entity.NotificationType.SYSTEM_ALERT;

        if (status == BookingStatus.ACCEPTED) {
            chefTitle = "Booking Accepted";
            chefMessage = "You have accepted booking #" + bookingId + ". Please prepare for the service.";

            custTitle = "Booking Confirmed!";
            custMessage = "Great news! Chef " + booking.getChef().getFullName() + " has accepted your booking request.";
            type = com.chefsystem.entity.NotificationType.BOOKING_ACCEPTED;

        } else if (status == BookingStatus.IN_PROGRESS) {
            // CONSTRAINT: Can only start on the booking date
            LocalDate today = LocalDate.now();
            if (!booking.getBookingDate().equals(today)) {
                String formattedDate = booking.getBookingDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
                throw new RuntimeException(
                        "Namaste Chef! This booking is scheduled for " + formattedDate
                                + ". You can start the service on that day only. Thank you!");
            }

            // NEW CONSTRAINT: Can only start at or after the scheduled time
            LocalTime nowTime = LocalTime.now();
            if (nowTime.isBefore(booking.getStartTime())) {
                throw new RuntimeException(
                        "Chef, it's still early! This booking is scheduled for " + booking.getStartTime()
                                + ". Please wait until the start time to begin. Shubh Din!");
            }

            booking.setActualStartTime(LocalDateTime.now());

            chefTitle = "Service Started";
            chefMessage = "You have started the service for booking #" + bookingId + ".";

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm:ss a");
            custTitle = "Chef is active";
            custMessage = "Chef " + booking.getChef().getFullName() + " has started the service. Actual start time: "
                    + booking.getActualStartTime().format(formatter);

        } else if (targetStatus == BookingStatus.SERVICE_DONE) {
            if (booking.getStatus() != BookingStatus.IN_PROGRESS) {
                throw new RuntimeException("Service must be 'In Progress' before it can be marked as done.");
            }

            // NEW CONSTRAINT: Must wait for the duration to complete
            if (booking.getActualStartTime() != null) {
                LocalDateTime completionTimeAllowed = booking.getActualStartTime()
                        .plusHours(booking.getDurationHours());
                if (LocalDateTime.now().isBefore(completionTimeAllowed)) {
                    long minutesLeft = java.time.Duration.between(LocalDateTime.now(), completionTimeAllowed)
                            .toMinutes();

                    if (!force) {
                        throw new RuntimeException(
                                "Chef, it seems you're finishing early! The booking duration is "
                                        + booking.getDurationHours()
                                        + " hours. Please continue the service for " + minutesLeft
                                        + " more minutes. Thank you!");
                    } else {
                        // Emergency Override Log
                        logAudit(booking, "EMERGENCY_STOP",
                                "Chef forced completion " + minutesLeft + " mins early. Reason: " + reason);

                        // NEW: Calculate Pro-rated Adjustment
                        long totalMinsExpected = (long) booking.getDurationHours() * 60;
                        long actualMinsWorked = totalMinsExpected - minutesLeft;
                        if (actualMinsWorked < 0)
                            actualMinsWorked = 0;

                        BigDecimal originalTotal = booking.getTotalAmount();

                        // Pro-rate based on minutes: (Rate * mins / 60) + Fees + Tax
                        BigDecimal hourlyRate = booking.getHourlyRate() != null ? booking.getHourlyRate()
                                : BigDecimal.ZERO;
                        BigDecimal subTotal = hourlyRate.multiply(new BigDecimal(actualMinsWorked))
                                .divide(new BigDecimal("60"), 2, java.math.RoundingMode.HALF_UP);
                        BigDecimal serviceFee = subTotal.multiply(SERVICE_FEE_PERCENTAGE).setScale(2,
                                java.math.RoundingMode.HALF_UP);
                        BigDecimal tax = subTotal.multiply(TAX_PERCENTAGE).setScale(2, java.math.RoundingMode.HALF_UP);
                        BigDecimal newTotal = subTotal.add(serviceFee).add(tax);

                        BigDecimal refundAmount = originalTotal.subtract(newTotal);

                        if (refundAmount.compareTo(BigDecimal.ZERO) > 0) {
                            // Update booking fields for final invoice
                            booking.setServiceFee(serviceFee);
                            booking.setTaxAmount(tax);
                            booking.setTotalAmount(newTotal);

                            logAudit(booking, "PRICE_ADJUSTMENT",
                                    String.format("Early finish adjustment. Original: ₹%s, New: ₹%s. Refund Due: ₹%s",
                                            originalTotal, newTotal, refundAmount));

                            // Trigger partial refund if already paid
                            if (booking.isPaid()) {
                                try {
                                    paymentService.processRefund(booking, refundAmount,
                                            "Early completion partial refund (Reason: " + reason + ")");
                                } catch (Exception e) {
                                    logAudit(booking, "REFUND_FAILED",
                                            "Failed to process partial refund: " + e.getMessage());
                                }
                            }
                        }
                    }
                }
            }

            if (booking.getActualEndTime() == null) {
                booking.setActualEndTime(LocalDateTime.now());
            }

            chefTitle = "Service Marked as Done";
            chefMessage = "You have finished the work for booking #" + bookingId + ". Awaiting customer confirmation.";

            custTitle = "Service Finished by Chef";
            custMessage = "Chef " + booking.getChef().getFullName()
                    + " has marked the service as done. Please confirm completion if you are satisfied.";

        } else if (status == BookingStatus.CANCELLED || status == BookingStatus.REJECTED) {
            chefTitle = "Booking " + status;
            chefMessage = "You have marked booking #" + bookingId + " as " + status + ".";

            custTitle = "Booking " + status;
            custMessage = "Your booking with Chef " + booking.getChef().getFullName() + " has been " + status + ".";
            type = com.chefsystem.entity.NotificationType.BOOKING_REJECTED;
        }

        // Final Save after all validations
        booking.setStatus(targetStatus);
        bookingRepository.save(booking);

        logAudit(booking, "STATUS_CHANGE",
                "Status updated by Chef " + booking.getChef().getFullName() + " to " + status);

        try {
            // Notify Chef
            notificationService.sendNotification(chefEmail, type, chefTitle, chefMessage, "/chef/booking/" + bookingId);

            // Notify Customer
            if (booking.getCustomer() != null && booking.getCustomer().getEmail() != null) {
                notificationService.sendNotification(booking.getCustomer().getEmail(), type, custTitle, custMessage,
                        "/customer/bookings");
            }
        } catch (Exception e) {
            System.err.println("Failed to send notification: " + e.getMessage());
        }
    }

    @Override
    @Deprecated
    public void acceptBooking(Long bookingId) {
        // Use updateBookingStatus(Long, BookingStatus, String) instead
    }

    @Override
    @Deprecated
    public void rejectBooking(Long bookingId) {
        // Use updateBookingStatus(Long, BookingStatus, String) instead
    }

    @Override
    @Deprecated
    public void startService(Long bookingId) {
        // Use updateBookingStatus(Long, BookingStatus, String) instead
    }

    @Override
    @Deprecated
    public void completeService(Long bookingId) {
        // Use updateBookingStatus(Long, BookingStatus, String) instead
    }

    @Override
    public Invoice generateInvoice(Long bookingId) {
        return null;
    }

    @Override
    public Invoice getInvoice(Long bookingId) {
        return null;
    }

    @Override
    public Booking getBookingDetails(Long bookingId) {
        return bookingRepository.findByIdWithDetails(bookingId).orElse(null);
    }

    @Override
    @Transactional
    public void customerCompleteService(Long bookingId, Long customerId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (!booking.getCustomer().getId().equals(customerId)) {
            throw new RuntimeException("Unauthorized: This booking belongs to another customer.");
        }

        // New Restriction: Only in-progress bookings on the scheduled date can be
        // marked as completed
        if (booking.getStatus() == BookingStatus.ACCEPTED) {
            throw new RuntimeException("You cannot mark completed before service started.");
        }

        // New Restriction: Customer can only mark as completed AFTER chef has marked it
        // as SERVICE_DONE
        if (booking.getStatus() == BookingStatus.ACCEPTED || booking.getStatus() == BookingStatus.IN_PROGRESS) {
            throw new RuntimeException("You can only mark as completed once the chef has finished the service.");
        }

        if (booking.getStatus() != BookingStatus.SERVICE_DONE) {
            throw new RuntimeException("This booking is not in a state that can be marked as completed.");
        }

        if (!booking.getBookingDate().equals(LocalDate.now())) {
            String formattedDate = booking.getBookingDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
            throw new RuntimeException("Customer, this service can only be marked as completed on its scheduled date ("
                    + formattedDate + "). Thank you!");
        }

        if (!booking.isPaid()) {
            throw new RuntimeException("Cannot complete booking: Payment has not been confirmed.");
        }

        // FR-7.1.4: Update status to Completed
        booking.setStatus(BookingStatus.COMPLETED);
        bookingRepository.save(booking);

        // FR-7.1.3: Trigger payment release to chef
        // Calculation: Total - Fee - Tax
        BigDecimal earnings = booking.getTotalAmount()
                .subtract(booking.getServiceFee() != null ? booking.getServiceFee() : BigDecimal.ZERO)
                .subtract(booking.getTaxAmount() != null ? booking.getTaxAmount() : BigDecimal.ZERO);

        ChefTransaction transaction = new ChefTransaction();
        transaction.setChef(booking.getChef());
        transaction.setBooking(booking);
        transaction.setType(ChefTransaction.TransactionType.CREDIT);
        transaction.setAmount(earnings);
        transaction.setStatus(ChefTransaction.TransactionStatus.COMPLETED);
        transaction.setDescription("Earnings released for booking #" + bookingId);
        chefTransactionRepository.save(transaction);

        // FR-7.1.5: Notify chef about earnings release
        // Note: Customer notification would require a separate
        // CustomerNotificationService
        // For now, only notifying the chef as NotificationService is chef-specific
        try {
            notificationService.sendNotification(
                    booking.getChef().getEmail(),
                    NotificationType.PAYMENT_RECEIVED,
                    "Earnings Released",
                    "Earnings of ₹" + earnings + " have been added to your balance for booking #" + bookingId,
                    "/chef/dashboard");
        } catch (Exception e) {
            // Log notification failure but don't block the completion
            System.err.println("Failed to send notification: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public void rateChef(Long bookingId, Long customerId, Integer rating, String comment) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (!booking.getCustomer().getId().equals(customerId)) {
            throw new RuntimeException("Unauthorized.");
        }

        // FR-7.2.2 & 7.3.2: Submission only for completed bookings
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new RuntimeException("Reviews can only be submitted for completed services.");
        }

        // FR-7.2.4: Rating only once per booking
        chefReviewRepository.findByBooking_Id(bookingId).ifPresent(r -> {
            // FR-7.3.5: Edit review within time window (e.g., 24 hours)
            if (r.getCreatedAt().plusHours(24).isBefore(LocalDateTime.now())) {
                throw new RuntimeException("Rating edit window (24h) has expired.");
            }
        });

        ChefReview review = chefReviewRepository.findByBooking_Id(bookingId).orElse(new ChefReview());
        review.setBooking(booking);
        review.setChef(booking.getChef());
        review.setCustomer(booking.getCustomer());
        review.setRating(rating);
        review.setComment(comment);
        review.setUpdatedAt(LocalDateTime.now());
        chefReviewRepository.save(review);

        // --- ADMIN SYNC BRIDGE ---
        try {
            // Find or link to Admin Review table
            com.chefsystem.admin.entity.Review adminReview = adminReviewRepository.findByBooking_Id(bookingId)
                    .orElse(new com.chefsystem.admin.entity.Review());

            // 1. Author: Find Admin Side 'User' record for this Customer
            adminUserRepository.findByEmail(booking.getCustomer().getEmail()).ifPresent(adminUser -> {
                adminReview.setUser(adminUser);
            });

            // 2. Recipient: Find Admin Side 'Chef' record for this ChefAccount
            adminUserRepository.findByEmail(booking.getChef().getEmail()).ifPresent(chefAdminUser -> {
                com.chefsystem.admin.entity.Chef adminChef = adminChefRepository.findByUserId(chefAdminUser.getId());
                if (adminChef != null) {
                    adminReview.setChef(adminChef);
                }
            });

            adminReview.setBooking(booking);
            adminReview.setChefAccount(booking.getChef());
            adminReview.setRating(rating);
            adminReview.setComment(comment);
            adminReview.setUpdatedAt(LocalDateTime.now());

            // Handle initial creation fields
            if (adminReview.getId() == null) {
                adminReview.setCreatedAt(LocalDateTime.now());
                adminReview.setHidden(false);
                adminReview.setFlagged(false);
            }

            // Only save if we at least have an author user (mandatory in schema)
            if (adminReview.getUser() != null) {
                adminReviewRepository.save(adminReview);
            }
        } catch (Exception e) {
            // Silently log or ignore to avoid breaking customer experience
        }
    }

    @Override
    public ChefReview getReview(Long bookingId) {
        return chefReviewRepository.findByBooking_Id(bookingId).orElse(null);
    }

    private void logAudit(Booking b, String action, String details) {
        if (auditLogRepository == null)
            return;
        BookingAuditLog log = new BookingAuditLog();
        log.setBooking(b);
        log.setAction(action);
        log.setDetails(details);
        log.setAdminEmail(null); // Not an admin action
        auditLogRepository.save(log);
    }
}
