package com.chefsystem.admin.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "refunds")
@Data
public class Refund {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    private String razorpayRefundId;
    private String stripeRefundId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    private String status; // CREATED, PROCESSED, FAILED

    private LocalDateTime createdAt = LocalDateTime.now();

    // Reason for refund
    private String reason;
}
