package com.chefsystem.admin.service;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.admin.entity.Payment;
import com.chefsystem.admin.entity.Transaction;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.admin.repository.PaymentRepository;
import com.chefsystem.admin.repository.TransactionRepository;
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

    // FR-6.1.1 Initiate Escrow (Create Order)
    public Payment initiatePayment(Booking booking) {
        try {
            Order order = razorpayService.createOrder(booking.getTotalAmount().doubleValue(), "bk_" + booking.getId());

            Payment payment = new Payment();
            payment.setBooking(booking);
            payment.setAmount(booking.getTotalAmount());
            payment.setRazorpayOrderId(order.get("id"));
            payment.setStatus("CREATED");

            return paymentRepository.save(payment);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initiate payment: " + e.getMessage());
        }
    }

    // FR-6.1.5 Track Status (Callback/Verify)
    public void verifyAndCompletePayment(Long bookingId, String paymentId, String signature) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        try {
            boolean valid = razorpayService.verifySignature(payment.getRazorpayOrderId(), paymentId, signature);
            if (valid) {
                payment.setStatus("PAID");
                payment.setRazorpayPaymentId(paymentId);
                payment.setRazorpaySignature(signature);
                paymentRepository.save(payment);

                // Log Transaction
                logTransaction(booking, Transaction.TransactionType.PAYMENT_IN, payment.getAmount(), paymentId,
                        "User payment via Razorpay");

                // Update Booking Status
                booking.setStatus(BookingStatus.ACCEPTED); // Using ACCEPTED as CONFIRMED equivalent in new Enum
                bookingRepository.save(booking);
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

    // FR-6.1.7 Refund
    public void processRefund(Booking booking, BigDecimal amount, String reason) {
        Payment payment = paymentRepository.findByBookingId(booking.getId()).orElse(null);
        if (payment != null && "PAID".equals(payment.getStatus())) {
            // Logic to call Razorpay Refund would go here
            payment.setStatus("REFUNDED");
            paymentRepository.save(payment);

            logTransaction(booking, Transaction.TransactionType.REFUND, amount,
                    "REF_" + System.currentTimeMillis(), reason);
        }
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
