package com.chefsystem.admin.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "platform_settings")
@Data
public class PlatformSettings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double serviceRadiusKm = 50.0;
    private Integer maxBookingHours = 12;
    private Integer cancellationWindowHours = 24;

    private Double taxRate = 5.0;
    private String taxType = "GST";

    private String defaultCurrency = "INR";
    private String supportedCurrencies = "INR,USD";

    private Boolean maintenanceModeActive = false;

    @Column(columnDefinition = "TEXT")
    private String maintenanceMessage = "System is under maintenance. Please check back later.";

    private LocalDateTime updatedAt;
    private String updatedBy;

    @PreUpdate
    @PrePersist
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
