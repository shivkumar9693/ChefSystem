package com.chefsystem.dto;

import lombok.Data;

@Data
public class PaymentVerificationRequestDTO {
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String razorpaySignature;
    private Long bookingId;

    // Stripe
    private String stripePaymentIntentId;
}
