package com.chefsystem.admin.service;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.admin.entity.BookingAuditLog;
import com.chefsystem.admin.entity.Payment;
import com.chefsystem.admin.entity.Transaction;
import com.chefsystem.admin.repository.BookingAuditLogRepository;
import com.chefsystem.admin.repository.PaymentRepository;
import com.chefsystem.admin.repository.TransactionRepository;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.service.RazorpayService;
import com.razorpay.Order;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Transactional
public class PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private RazorpayService razorpayService;

    @Autowired
    private com.chefsystem.service.StripeService stripeService;

    @Autowired
    private BookingAuditLogRepository auditLogRepository;

    // FR-6.1.1 Initiate Escrow (Create PaymentIntent)
    public Payment initiatePayment(Booking booking) {
        // Find existing record or create new
        Payment payment = paymentRepository.findByBookingId(booking.getId()).orElse(new Payment());

        if ("PAID".equals(payment.getStatus())) {
            throw new RuntimeException("This booking has already been paid for.");
        }

        try {
            // Always create a NEW PaymentIntent to ensure current settings (like UPI) are
            // applied
            com.stripe.model.PaymentIntent intent = stripeService.createPaymentIntent(
                    booking.getTotalAmount().doubleValue(),
                    "inr",
                    booking.getCustomer().getEmail());

            payment.setBooking(booking);
            payment.setAmount(booking.getTotalAmount());
            payment.setCurrency("INR");
            payment.setStripePaymentIntentId(intent.getId());
            payment.setStripeClientSecret(intent.getClientSecret());
            payment.setStatus("CREATED");
            payment.setPaymentMethod("Stripe"); // Defaulting to Stripe for new initiations

            return paymentRepository.save(payment);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initiate payment: " + e.getMessage());
        }
    }

    // Razorpay Verification (Legacy/Alternative)
    public void verifyAndCompletePayment(Long bookingId, String paymentId, String signature) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        try {
            boolean valid = razorpayService.verifySignature(payment.getRazorpayOrderId(), paymentId, signature);
            if (valid) {
                payment.setPaymentMethod("Razorpay");
                completePayment(booking, payment, paymentId, "User payment via Razorpay");
            } else {
                payment.setStatus("FAILED");
                paymentRepository.save(payment);
                throw new RuntimeException("Invalid Signature");
            }
        } catch (Exception e) {
            payment.setStatus("FAILED");
            paymentRepository.save(payment);
            throw new RuntimeException("Payment verification failed");
        }
    }

    // Stripe Verification
    public void verifyAndCompleteStripePayment(Long bookingId, String paymentIntentId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        if (!payment.getStripePaymentIntentId().equals(paymentIntentId)) {
            throw new RuntimeException("Payment Intent mismatch");
        }

        try {
            com.stripe.model.PaymentIntent intent = stripeService.retrievePaymentIntent(paymentIntentId);
            if ("succeeded".equals(intent.getStatus())) {
                payment.setPaymentMethod("Stripe");
                completePayment(booking, payment, paymentIntentId, "User payment via Stripe");
            } else {
                // Payment not successful yet
                throw new RuntimeException("Payment not succeeded. Status: " + intent.getStatus());
            }
        } catch (Exception e) {
            throw new RuntimeException("Stripe verification failed: " + e.getMessage());
        }
    }

    @Autowired
    private PayoutService payoutService;

    private void completePayment(Booking booking, Payment payment, String refId, String desc) {
        payment.setStatus("PAID");
        // For Stripe, we might store the intent ID again or just leave it.
        // Logic requires common completion flow.
        paymentRepository.save(payment);

        // Log Transaction
        logTransaction(booking, Transaction.TransactionType.PAYMENT_IN, payment.getAmount(), refId, desc);

        // Update Booking Status
        booking.setPaid(true);
        // Removed: booking.setStatus(BookingStatus.ACCEPTED);
        // Logic: Bookings must be manually accepted by the Chef, even after payment.
        bookingRepository.save(booking);

        // Create Pending Payout for Chef
        payoutService.createPendingPayout(booking);

        // Audit Log
        logAudit(booking, "PAYMENT_COMPLETED",
                "Payment of " + payment.getAmount() + " verified via " + payment.getPaymentMethod());
    }

    // FR-6.1.7 Refund
    public void processRefund(Booking booking, BigDecimal amount, String reason) {
        Payment payment = paymentRepository.findByBookingId(booking.getId()).orElse(null);
        if (payment != null && ("PAID".equals(payment.getStatus()) || "PARTIAL_REFUND".equals(payment.getStatus()))) {

            BigDecimal currentRefunded = payment.getRefundedAmount() != null ? payment.getRefundedAmount()
                    : BigDecimal.ZERO;

            BigDecimal newRefundedTotal = currentRefunded.add(amount);
            payment.setRefundedAmount(newRefundedTotal);

            // Logic to determine status
            if (newRefundedTotal.compareTo(payment.getAmount()) >= 0) {
                payment.setStatus("REFUNDED");
                booking.setPaid(false);
            } else {
                payment.setStatus("PARTIAL_REFUND");
                // Booking remains paid=true as some amount is still with the system
            }

            paymentRepository.save(payment);
            bookingRepository.save(booking);

            logTransaction(booking, Transaction.TransactionType.REFUND, amount,
                    "REF_" + System.currentTimeMillis(), reason);

            // Audit Log
            logAudit(booking, "REFUND_PROCESSED", "Refund of " + amount + " processed. Reason: " + reason);
        }
    }

    private void logAudit(Booking b, String action, String details) {
        BookingAuditLog log = new BookingAuditLog();
        log.setBooking(b);
        log.setAction(action);
        log.setDetails(details);
        log.setAdminEmail("SYSTEM"); // Triggered by system flow
        auditLogRepository.save(log);
    }

    private Transaction logTransaction(Booking b, Transaction.TransactionType type, BigDecimal amt, String ref,
            String desc) {
        Transaction t = new Transaction();
        t.setBooking(b);
        t.setType(type);
        t.setAmount(amt);
        t.setReferenceId(ref);
        t.setDescription(desc);
        return transactionRepository.save(t);
    }
}
