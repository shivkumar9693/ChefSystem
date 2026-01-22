package com.chefsystem.admin.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "platform_settings_version")
@Data
public class PlatformSettingsVersion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "settings_id")
    private PlatformSettings settings;

    private Integer versionNumber;

    @Column(columnDefinition = "TEXT") // Changed from JSON to TEXT for better compatibility
    private String configData;

    private LocalDateTime changedAt = LocalDateTime.now();
    private String changedBy;
    private String changeSummary;
}
