package com.chefsystem.service;

import com.chefsystem.dto.map.ChefMapDTO;
import java.util.List;

public interface ChefDiscoveryService {
    List<ChefMapDTO> findChefsNearby(Double latitude, Double longitude, Double radiusInKm);
}
