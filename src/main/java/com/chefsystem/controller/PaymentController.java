package com.chefsystem.controller;

import com.chefsystem.dto.PaymentInitResponseDTO;
import com.chefsystem.dto.PaymentVerificationRequestDTO;
import com.chefsystem.entity.Booking;
import com.chefsystem.entity.Customer;
import com.chefsystem.admin.entity.Payment;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.admin.service.PaymentService;
import com.chefsystem.security.CustomerUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final BookingRepository bookingRepository;

    @Value("${razorpay.key.id}")
    private String razorpayKeyId;

    @Value("${stripe.api.public-key}")
    private String stripePublicKey;

    @PostMapping("/initiate")
    public ResponseEntity<?> initiatePayment(@RequestParam Long bookingId,
            @AuthenticationPrincipal CustomerUserDetails userDetails) {
        if (bookingId == null) {
            throw new RuntimeException("Booking ID is required");
        }
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // Security check: ensure the booking belongs to the current user
        if (!booking.getCustomer().getId().equals(userDetails.getCustomer().getId())) {
            return ResponseEntity.status(403).body("Unauthorized access to booking");
        }

        Payment payment = paymentService.initiatePayment(booking);
        Customer customer = userDetails.getCustomer();

        PaymentInitResponseDTO response = new PaymentInitResponseDTO();
        // Stripe Fields
        response.setStripePublicKey(stripePublicKey);
        response.setStripeClientSecret(payment.getStripeClientSecret());

        // Legacy/Razorpay Fields (Optional, kept for backward compatibility if needed)
        // response.setOrderId(payment.getRazorpayOrderId());
        // response.setRazorpayKey(razorpayKeyId);

        response.setAmount(payment.getAmount());
        response.setCurrency(payment.getCurrency());
        response.setCustomerName(customer.getFullName());
        response.setCustomerEmail(customer.getEmail());
        response.setCustomerPhone(customer.getPhone());
        response.setBookingId(bookingId);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verifyPayment(@RequestBody PaymentVerificationRequestDTO request,
            @AuthenticationPrincipal CustomerUserDetails userDetails) {
        try {
            if (request.getStripePaymentIntentId() != null) {
                // Stripe Verification
                paymentService.verifyAndCompleteStripePayment(
                        request.getBookingId(),
                        request.getStripePaymentIntentId());
            } else {
                // Razorpay Verification (Legacy)
                paymentService.verifyAndCompletePayment(
                        request.getBookingId(),
                        request.getRazorpayPaymentId(),
                        request.getRazorpaySignature());
            }

            return ResponseEntity.ok(Map.of("status", "success", "message", "Payment verified and booking confirmed"));
        } catch (Exception e) {
            return ResponseEntity.status(400).body(Map.of("status", "error", "message", e.getMessage()));
        }
    }
}
