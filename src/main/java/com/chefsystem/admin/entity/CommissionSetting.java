package com.chefsystem.admin.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "commission_settings")
@Data
public class CommissionSetting extends BaseEntity {

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal commissionPercentage = new BigDecimal("15.00"); // Default 15%

    @Column(nullable = false)
    private boolean isActive = true;

    private String description;

    private String updatedBy;

    private LocalDateTime effectiveFrom = LocalDateTime.now();
}
