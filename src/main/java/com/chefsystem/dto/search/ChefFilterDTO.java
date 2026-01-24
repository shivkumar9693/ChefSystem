package com.chefsystem.dto.search;

import com.chefsystem.entity.AvailabilityStatus;
import lombok.Data;
import java.math.BigDecimal;

@Data
@lombok.NoArgsConstructor
@lombok.AllArgsConstructor
public class ChefFilterDTO {
    private String query; // Name or keyword
    private String cuisine; // e.g., Indian, Italian
    private String locationText; // New: Manual city/address search
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private AvailabilityStatus status;
    private Double latitude;
    private Double longitude;
    private Double distanceKm = 20.0;
}
