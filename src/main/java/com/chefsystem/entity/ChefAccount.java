package com.chefsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "chef_accounts")
@Data
public class ChefAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, unique = true)
    private String phone;

    @Column(nullable = false)
    private String passwordHash;

    private String city;
    private String country;
    private String preferredLanguage;

    // Profile Details
    @Column(columnDefinition = "TEXT")
    private String bio;

    private Integer experienceYears;

    @Column(columnDefinition = "TEXT")
    private String specialties; // Comma separated for simplicity in this module

    private Double serviceRadiusKm;
    private String profilePhotoUrl;

    @Column(columnDefinition = "TEXT")
    private String galleryImagesUrls;

    // New Fields for Profile Management
    @Column(precision = 10, scale = 2)
    private java.math.BigDecimal hourlyRate;

    private Double latitude;
    private Double longitude;

    @Column(columnDefinition = "TEXT")
    private String certifications; // Comma-separated or JSON

    @Enumerated(EnumType.STRING)
    private ChefStatus accountStatus = ChefStatus.PENDING_OTP;

    @Enumerated(EnumType.STRING)
    private AvailabilityStatus availabilityStatus = AvailabilityStatus.OFFLINE;

    // Security & Compliance
    private boolean isTwoFactorEnabled = false;
    private String twoFactorSecret; // Encrypted secret for 2FA

    private String resetToken;
    private LocalDateTime resetTokenExpiry;

    private boolean consentGdpr = false;
    private LocalDateTime consentDate;

    // Encrypted Documents (flag only, actual docs separate)
    private boolean idDocumentEncrypted = true;

    // Payout Settings
    @OneToOne(mappedBy = "chef", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @lombok.ToString.Exclude
    private ChefPayoutSettings payoutSettings;

    // Verification Documents
    private String governmentIdUrl;
    private String hygieneCertificateUrl;

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();
    // Force Recompile
}
