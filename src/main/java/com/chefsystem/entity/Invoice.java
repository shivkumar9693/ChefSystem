package com.chefsystem.entity;

import com.chefsystem.admin.entity.Booking;
import com.chefsystem.admin.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "invoices")
@Data
@EqualsAndHashCode(callSuper = true)
public class Invoice extends BaseEntity {

    @OneToOne
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(unique = true, nullable = false)
    private String invoiceNumber;

    @Column(nullable = false)
    private LocalDateTime issueDate;

    // Financials
    private BigDecimal baseAmount;
    private BigDecimal taxAmount; // e.g., GST
    private BigDecimal platformFee;
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    private InvoiceStatus status;

    private String pdfUrl; // Stores generated PDF link/path

    public enum InvoiceStatus {
        DRAFT, ISSUED, PAID, CANCELLED
    }
}
