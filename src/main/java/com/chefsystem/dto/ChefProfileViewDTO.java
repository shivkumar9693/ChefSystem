package com.chefsystem.dto;

import com.chefsystem.entity.AvailabilityStatus;
import com.chefsystem.entity.GalleryImage;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class ChefProfileViewDTO {
    private Long id;
    private String fullName;
    private String profilePhotoUrl;
    private String bio;
    private Integer experienceYears;
    private String specialties; // List view could parse this
    private BigDecimal hourlyRate;
    private AvailabilityStatus availabilityStatus;
    private Double serviceRadiusKm;
    private String certifications;

    // Calculated
    private Double averageRating;
    private Long totalReviews;
    private List<GalleryImage> galleryImages; // Use DTO ideally but Entity fine for now
    private boolean isMyProfile;
}
