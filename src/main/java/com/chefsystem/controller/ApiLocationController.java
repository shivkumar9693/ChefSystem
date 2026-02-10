package com.chefsystem.controller;

import com.chefsystem.dto.map.ChefMapDTO;
import com.chefsystem.dto.map.LocationUpdateDTO;
import com.chefsystem.security.CustomerUserDetails;
import com.chefsystem.service.ChefDiscoveryService;
import com.chefsystem.service.CustomerLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customer")
@RequiredArgsConstructor
public class ApiLocationController {

    private final CustomerLocationService customerLocationService;
    private final ChefDiscoveryService chefDiscoveryService;
    private final com.chefsystem.service.ChefSearchService chefSearchService;

    @PostMapping("/location")
    public ResponseEntity<Void> updateLocation(@AuthenticationPrincipal CustomerUserDetails userDetails,
            @RequestBody LocationUpdateDTO dto) {
        customerLocationService.updateLocation(userDetails.getCustomer().getId(), dto);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/nearby-chefs")
    public ResponseEntity<List<?>> getNearbyChefs(
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) Double radius,
            @RequestParam(required = false) String locationText) {

        // Strategy 1: Text-based City Search (if map fails or user types city)
        if (locationText != null && !locationText.trim().isEmpty()) {
            com.chefsystem.dto.search.ChefFilterDTO filter = new com.chefsystem.dto.search.ChefFilterDTO();
            filter.setLocationText(locationText);
            if (latitude != null && longitude != null) {
                filter.setLatitude(latitude);
                filter.setLongitude(longitude);
            }
            // Reuse search service which does text matching on City/Country
            return ResponseEntity.ok(chefSearchService.searchChefs(filter));
        }

        // Strategy 2: Coordinate Search
        if (latitude != null && longitude != null) {
            return ResponseEntity.ok(chefDiscoveryService.findChefsNearby(latitude, longitude, radius));
        }

        return ResponseEntity.ok(List.of());
    }
}
