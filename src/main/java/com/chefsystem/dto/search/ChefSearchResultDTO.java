package com.chefsystem.dto.search;

import com.chefsystem.entity.AvailabilityStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChefSearchResultDTO {
    private Long id;
    private String fullName;
    private String profilePhotoUrl;
    private String specialties;
    private java.math.BigDecimal hourlyRate;
    private Integer experienceYears;
    private AvailabilityStatus availabilityStatus;
    private Double distanceKm; // Null if location not provided
    private String city;
    private String country;

    // For Map Pinning
    private Double latitude;
    private Double longitude;
}
