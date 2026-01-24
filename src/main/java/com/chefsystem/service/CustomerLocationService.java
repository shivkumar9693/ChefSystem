package com.chefsystem.service;

import com.chefsystem.dto.map.LocationUpdateDTO;
import com.chefsystem.entity.Customer;

public interface CustomerLocationService {
    void updateLocation(Long customerId, LocationUpdateDTO dto);

    Customer getCustomer(Long customerId);
}
