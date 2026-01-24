package com.chefsystem.dto.map;

import lombok.Data;

@Data
public class LocationUpdateDTO {
    private Double latitude;
    private Double longitude;
    private String currentAddress;
    private String country;
    private String city;
}
