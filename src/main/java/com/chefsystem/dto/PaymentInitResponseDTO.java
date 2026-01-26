package com.chefsystem.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PaymentInitResponseDTO {
    private String orderId;
    private String razorpayKey;
    private BigDecimal amount;
    private String currency;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private Long bookingId;

    // Stripe
    private String stripePublicKey;
    private String stripeClientSecret;
}
