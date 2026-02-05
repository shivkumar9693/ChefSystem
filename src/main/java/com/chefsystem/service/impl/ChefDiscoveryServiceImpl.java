package com.chefsystem.service.impl;

import com.chefsystem.dto.map.ChefMapDTO;
import com.chefsystem.entity.ChefAccount;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.service.ChefDiscoveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChefDiscoveryServiceImpl implements ChefDiscoveryService {

    private final ChefAccountRepository chefAccountRepository;

    @Override
    public List<ChefMapDTO> findChefsNearby(Double latitude, Double longitude, Double radiusInKm) {
        if (latitude == null || longitude == null) {
            return List.of();
        }

        // Default to global search if no radius limit specified
        Double searchRadius = radiusInKm != null ? radiusInKm : 50000.0;

        // Native query fetches chefs and calculates distance
        List<ChefAccount> chefs = chefAccountRepository.findNearbyChefs(latitude, longitude, searchRadius);

        return chefs.stream()
                .map(chef -> {
                    double distance = calculateDistance(latitude, longitude, chef.getLatitude(), chef.getLongitude());
                    return new ChefMapDTO(
                            chef.getId(),
                            chef.getFullName(),
                            chef.getLatitude(),
                            chef.getLongitude(),
                            chef.getAccountStatus(),
                            chef.getAvailabilityStatus(),
                            chef.getProfilePhotoUrl(),
                            chef.getHourlyRate(),
                            chef.getSpecialties(),
                            chef.getCity(),
                            chef.getCountry(),
                            Math.round(distance * 10.0) / 10.0 // Round to 1 decimal
                    );
                })
                .collect(Collectors.toList());
    }

    // Fallback/Redundant calculation for entity mapping if native query value isn't
    // easily mapped without an Interface Projection
    private double calculateDistance(double startLat, double startLong, double endLat, double endLong) {
        double dLat = Math.toRadians((endLat - startLat));
        double dLong = Math.toRadians((endLong - startLong));

        startLat = Math.toRadians(startLat);
        endLat = Math.toRadians(endLat);

        double a = haversin(dLat) + Math.cos(startLat) * Math.cos(endLat) * haversin(dLong);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return 6371 * c; // Earth's radius in KM
    }

    private double haversin(double val) {
        return Math.pow(Math.sin(val / 2), 2);
    }
}
