package com.chefsystem.service.impl;

import com.chefsystem.dto.CustomerRegistrationDTO;
import com.chefsystem.entity.Customer;
import com.chefsystem.entity.CustomerStatus;
import com.chefsystem.repository.CustomerRepository;
import com.chefsystem.service.CustomerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public Customer register(CustomerRegistrationDTO dto) {
        if (customerRepository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("Email already pending or active");
        }
        if (customerRepository.existsByPhone(dto.getPhone())) {
            throw new RuntimeException("Phone already registered");
        }

        Customer customer = new Customer();
        customer.setFullName(dto.getFullName());
        customer.setEmail(dto.getEmail());
        customer.setPhone(dto.getPhone());
        customer.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        customer.setCountry(dto.getCountry());
        customer.setCity(dto.getCity());
        customer.setPreferredLanguage(dto.getPreferredLanguage());
        customer.setStatus(CustomerStatus.PENDING_OTP);

        generateAndSendOtp(customer);

        return customerRepository.save(customer);
    }

    @Override
    @Transactional
    public void verifyOtp(String email, String otp) {
        Customer customer = customerRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (customer.getOtp() == null || !customer.getOtp().equals(otp)) {
            throw new RuntimeException("Invalid OTP");
        }

        if (customer.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP Expired");
        }

        // OTP Valid
        customer.setOtp(null);
        customer.setOtpExpiry(null);
        if (customer.getStatus() == CustomerStatus.PENDING_OTP) {
            customer.setStatus(CustomerStatus.ACTIVE);
            log.info("Customer account activated: " + email);
        }
    }

    @Override
    @Transactional
    public void initiateForgotPassword(String email) {
        Customer customer = customerRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        generateAndSendOtp(customer);
        customerRepository.save(customer);
    }

    @Override
    @Transactional
    public void resetPassword(String email, String otp, String newPassword) {
        Customer customer = customerRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (customer.getOtp() == null || !customer.getOtp().equals(otp)) {
            throw new RuntimeException("Invalid OTP");
        }
        if (customer.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP Expired");
        }

        customer.setPasswordHash(passwordEncoder.encode(newPassword));
        customer.setOtp(null);
        customer.setOtpExpiry(null);
        log.info("Password reset for: " + email);
    }

    @Override
    @Transactional
    public void resendOtp(String email) {
        Customer customer = customerRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        generateAndSendOtp(customer);
        customerRepository.save(customer);
    }

    private void generateAndSendOtp(Customer customer) {
        String otp = String.format("%06d", new Random().nextInt(999999));
        customer.setOtp(otp);
        customer.setOtpExpiry(LocalDateTime.now().plusMinutes(10));

        // MOCK SENDING - PRINT TO CONSOLE
        System.out.println("=================================================");
        System.out.println("   OTP FOR " + customer.getEmail() + ": " + otp);
        System.out.println("=================================================");
    }
}
