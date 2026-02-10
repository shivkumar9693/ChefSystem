package com.chefsystem.service.impl;

import com.chefsystem.dto.search.ChefFilterDTO;
import com.chefsystem.dto.search.ChefSearchResultDTO;
import com.chefsystem.entity.ChefAccount;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.service.ChefSearchService;
import com.chefsystem.util.ChefSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChefSearchServiceImpl implements ChefSearchService {

    private final ChefAccountRepository chefAccountRepository;

    @Override
    public List<ChefSearchResultDTO> searchChefs(ChefFilterDTO filter) {

        // 1. If location radius is primary filter and query is empty, use native
        // Haversine
        // (Optimized for location only)
        if (filter.getLatitude() != null && filter.getLongitude() != null &&
                (filter.getQuery() == null || filter.getQuery().isEmpty()) &&
                (filter.getCuisine() == null || filter.getCuisine().isEmpty()) &&
                filter.getMinPrice() == null && filter.getMaxPrice() == null) {

            return searchNearbyNative(filter);
        }

        // 2. Otherwise use JPA Specifications for complex filtering (Cuisine + Price +
        // Name)
        // Note: JPA Criteria API + Haversine is complex, so we do in-memory distance
        // filter if needed
        Specification<ChefAccount> spec = ChefSpecifications.filterChefs(
                filter.getQuery(),
                filter.getCuisine(),
                filter.getMinPrice(),
                filter.getMaxPrice(),
                filter.getLocationText());

        List<ChefAccount> chefs = chefAccountRepository.findAll(spec);

        // 3. Post-process: Filter by Distance if location provided
        if (filter.getLatitude() != null && filter.getLongitude() != null) {
            chefs = chefs.stream()
                    .filter(chef -> {
                        if (chef.getLatitude() == null || chef.getLongitude() == null)
                            return false;
                        double dist = calculateDistance(filter.getLatitude(), filter.getLongitude(), chef.getLatitude(),
                                chef.getLongitude());

                        // Check Chef's Service Radius
                        double chefServiceRadius = chef.getServiceRadiusKm() != null ? chef.getServiceRadiusKm() : 20.0;
                        if (dist > chefServiceRadius)
                            return false;

                        // Check User's Search Radius (if specified)
                        if (filter.getDistanceKm() != null && dist > filter.getDistanceKm())
                            return false;

                        return true;
                    })
                    .sorted(Comparator.comparingDouble(chef -> calculateDistance(filter.getLatitude(),
                            filter.getLongitude(), chef.getLatitude(), chef.getLongitude())))
                    .collect(Collectors.toList());
        }

        // 4. Map to DTO
        return chefs.stream()
                .map(chef -> mapToDTO(chef, filter.getLatitude(), filter.getLongitude()))
                .collect(Collectors.toList());
    }

    private List<ChefSearchResultDTO> searchNearbyNative(ChefFilterDTO filter) {
        // If user didn't specify a radius, use a large default (e.g., 50000 km) to
        // effectively disable this limit
        // and rely on the chef's service radius check in the query.
        Double radius = filter.getDistanceKm() != null ? filter.getDistanceKm() : 50000.0;

        List<ChefAccount> chefs = chefAccountRepository.findNearbyChefs(filter.getLatitude(), filter.getLongitude(),
                radius);
        return chefs.stream()
                .map(chef -> mapToDTO(chef, filter.getLatitude(), filter.getLongitude()))
                .collect(Collectors.toList());
    }

    private ChefSearchResultDTO mapToDTO(ChefAccount chef, Double userLat, Double userLng) {
        Double dist = null;
        if (userLat != null && userLng != null && chef.getLatitude() != null && chef.getLongitude() != null) {
            dist = calculateDistance(userLat, userLng, chef.getLatitude(), chef.getLongitude());
            dist = Math.round(dist * 10.0) / 10.0;
        }

        return new ChefSearchResultDTO(
                chef.getId(),
                chef.getFullName(),
                chef.getProfilePhotoUrl(),
                chef.getSpecialties(),
                chef.getHourlyRate(),
                chef.getExperienceYears(),
                chef.getAvailabilityStatus(),
                dist,
                chef.getCity(),
                chef.getCountry(),
                chef.getLatitude(),
                chef.getLongitude());
    }

    private double calculateDistance(double startLat, double startLong, double endLat, double endLong) {
        double dLat = Math.toRadians((endLat - startLat));
        double dLong = Math.toRadians((endLong - startLong));
        double a = Math.pow(Math.sin(dLat / 2), 2) + Math.cos(Math.toRadians(startLat))
                * Math.cos(Math.toRadians(endLat)) * Math.pow(Math.sin(dLong / 2), 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return 6371 * c;
    }
}
