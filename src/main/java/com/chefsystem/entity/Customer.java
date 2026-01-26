package com.chefsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "customers")
@Data
public class Customer {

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

    private String country;
    private String city;
    private String preferredLanguage;

    // Location Data
    private Double latitude;
    private Double longitude;
    private String currentAddress;

    @Enumerated(EnumType.STRING)
    private CustomerStatus status = CustomerStatus.PENDING_OTP;

    // OTP Logic
    private String otp;
    private LocalDateTime otpExpiry;

    // Auditing
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
    // Force Recompile
}
