package com.chefsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "chef_payout_settings")
@Data
public class ChefPayoutSettings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chef_account_id", nullable = false, unique = true)
    private ChefAccount chef;

    // Bank Details
    private String bankAccountNumber;
    private String ifscCode;
    private String bankName;
    private String accountHolderName;

    // Wallet Details
    private String upiId;

    // Stripe Details
    private String stripeAccountId;

    @Enumerated(EnumType.STRING)
    private PayoutMethod preferredMethod = PayoutMethod.BANK_TRANSFER;

    private boolean isVerified = false;

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    public enum PayoutMethod {
        BANK_TRANSFER, UPI_WALLET, STRIPE
    }
}
