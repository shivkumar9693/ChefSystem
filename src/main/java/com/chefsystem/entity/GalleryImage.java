package com.chefsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "gallery_images")
@Data
public class GalleryImage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chef_id", nullable = false)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private ChefAccount chef;

    @Column(nullable = false)
    private String imageUrl;

    private String caption;
    private boolean isFeatured;

    // Admin Moderation
    @Enumerated(EnumType.STRING)
    private VerificationStatus status = VerificationStatus.PENDING;

    private Integer displayCmd;

    private LocalDateTime createdAt = LocalDateTime.now();

    // Enum helper for this file instead of separate file (if allowed, else
    // separate)
    public enum VerificationStatus {
        PENDING, APPROVED, REJECTED
    }
}
