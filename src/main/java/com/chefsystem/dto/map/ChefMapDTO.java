package com.chefsystem.dto.map;

import com.chefsystem.entity.AvailabilityStatus;
import com.chefsystem.entity.ChefStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChefMapDTO {
    private Long id;
    private String fullName;
    private Double latitude;
    private Double longitude;
    private ChefStatus accountStatus;
    private AvailabilityStatus availabilityStatus;
    private String profilePhotoUrl;
    private BigDecimal hourlyRate;
    private String specialties;
    private String city;
    private String country;
    // Calculated field
    private Double distanceKm;
}
