package com.chefsystem.service.impl;

import com.chefsystem.dto.map.LocationUpdateDTO;
import com.chefsystem.entity.Customer;
import com.chefsystem.repository.CustomerRepository;
import com.chefsystem.service.CustomerLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerLocationServiceImpl implements CustomerLocationService {

    private final CustomerRepository customerRepository;

    @Override
    @Transactional
    public void updateLocation(Long customerId, LocationUpdateDTO dto) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        if (dto.getLatitude() != null && dto.getLongitude() != null) {
            customer.setLatitude(dto.getLatitude());
            customer.setLongitude(dto.getLongitude());
        }
        if (dto.getCurrentAddress() != null) {
            customer.setCurrentAddress(dto.getCurrentAddress());
        }
        if (dto.getCity() != null) {
            customer.setCity(dto.getCity());
        }
        if (dto.getCountry() != null) {
            customer.setCountry(dto.getCountry());
        }
        customerRepository.save(customer);
    }

    @Override
    public Customer getCustomer(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));
    }
}
