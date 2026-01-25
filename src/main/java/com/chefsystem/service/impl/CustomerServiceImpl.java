package com.chefsystem.service.impl;

import com.chefsystem.dto.CustomerRegistrationDTO;
import com.chefsystem.entity.Customer;
import com.chefsystem.entity.CustomerStatus;
import com.chefsystem.repository.AdminUserRepository;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.CustomerRepository;
import com.chefsystem.service.CustomerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final ChefAccountRepository chefAccountRepository;
    private final AdminUserRepository adminUserRepository; // For AdminUser checks
    private final com.chefsystem.admin.repository.UserRepository userRepository; // For shadow User entities
    private final PasswordEncoder passwordEncoder;
    private final com.chefsystem.service.MailService mailService;
    private final com.chefsystem.service.OtpService otpService;

    @Override
    @Transactional
    public Customer register(CustomerRegistrationDTO dto) {
        String email = dto.getEmail().trim().toLowerCase();
        String phone = dto.getPhone().trim();

        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException("Email already registered as a customer");
        }
        if (chefAccountRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException("This email is already registered as a Chef account");
        }
        if (adminUserRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException("This email is already registered as an Admin account");
        }
        if (customerRepository.existsByPhone(phone)) {
            throw new RuntimeException("Phone number already registered with another customer");
        }
        if (chefAccountRepository.existsByPhone(phone)) {
            throw new RuntimeException("Phone number already registered with a Chef account");
        }

        Customer customer = new Customer();
        customer.setFullName(dto.getFullName());
        customer.setEmail(email);
        customer.setPhone(phone);
        customer.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        customer.setCountry(dto.getCountry());
        customer.setCity(dto.getCity());
        customer.setPreferredLanguage(dto.getPreferredLanguage());
        customer.setStatus(CustomerStatus.PENDING_OTP);

        // Save first to catch DB constraints BEFORE sending email
        customer = customerRepository.saveAndFlush(customer);

        // Create shadow User entity for common auth features (like common OTP)
        com.chefsystem.admin.entity.User shadowUser = new com.chefsystem.admin.entity.User();
        shadowUser.setEmail(email);
        shadowUser.setFullName(dto.getFullName());
        shadowUser.setPassword(customer.getPasswordHash());
        shadowUser.setRole(com.chefsystem.admin.entity.User.Role.CUSTOMER);
        shadowUser.setPhoneNumber(phone);
        shadowUser.setEnabled(true);
        userRepository.save(shadowUser);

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
        customerRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        // Ensure shadow user exists (migration for existing users)
        userRepository.findByEmail(email).orElseGet(() -> {
            Customer c = customerRepository.findByEmail(email).get();
            com.chefsystem.admin.entity.User u = new com.chefsystem.admin.entity.User();
            u.setEmail(c.getEmail());
            u.setFullName(c.getFullName());
            u.setPassword(c.getPasswordHash());
            u.setRole(com.chefsystem.admin.entity.User.Role.CUSTOMER);
            u.setEnabled(true);
            return userRepository.save(u);
        });

        otpService.generatePasswordResetOtp(email);
    }

    @Override
    @Transactional
    public void resetPassword(String email, String otp, String newPassword) {
        Customer customer = customerRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        if (!otpService.validateOtp(email, otp, com.chefsystem.entity.Otp.OtpPurpose.PASSWORD_RESET)) {
            throw new RuntimeException("Invalid or expired OTP");
        }

        String encodedPassword = passwordEncoder.encode(newPassword);
        customer.setPasswordHash(encodedPassword);
        customerRepository.save(customer);

        // Sync with Shadow User entity
        userRepository.findByEmail(email).ifPresent(user -> {
            user.setPassword(encodedPassword);
            user.setLastPasswordChange(LocalDateTime.now());
            userRepository.save(user);
        });

        otpService.markOtpAsUsed(email, otp, com.chefsystem.entity.Otp.OtpPurpose.PASSWORD_RESET);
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
        String otp = String.format("%06d", new java.util.Random().nextInt(999999));
        customer.setOtp(otp);
        customer.setOtpExpiry(LocalDateTime.now().plusMinutes(10));

        String htmlBody = com.chefsystem.util.EmailTemplates.getOtpTemplate(customer.getFullName(), otp,
                "registration");
        mailService.sendHtml(customer.getEmail(), "ChefSystem - Verification Code", htmlBody);
    }
}
