package com.chefsystem.service.impl;

import com.chefsystem.dto.CustomerRegistrationDTO;
import com.chefsystem.entity.Customer;
import com.chefsystem.entity.CustomerOtp;
import com.chefsystem.entity.CustomerStatus;
import com.chefsystem.repository.AdminUserRepository;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.CustomerOtpRepository;
import com.chefsystem.repository.CustomerRepository;
import com.chefsystem.service.CustomerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final CustomerOtpRepository customerOtpRepository;

    @Override
    @Transactional
    public void initiateRegistration(String email, String phone) {
        email = email.trim().toLowerCase();
        phone = phone.trim();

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

        // Generate OTP
        String otp = String.format("%06d", new java.util.Random().nextInt(999999));

        // Save OTP for temporary use
        CustomerOtp customerOtp = new CustomerOtp();
        customerOtp.setEmail(email);
        customerOtp.setOtpCode(otp);
        customerOtp.setExpiryTime(java.time.LocalDateTime.now().plusMinutes(10));

        customerOtpRepository.deleteByEmail(email);
        customerOtpRepository.save(customerOtp);

        String htmlBody = com.chefsystem.util.EmailTemplates.getOtpTemplate("Customer", otp, "registration");
        mailService.sendHtml(email, "ChefSystem - Verification Code", htmlBody);
    }

    @Override
    @Transactional
    public Customer completeRegistration(CustomerRegistrationDTO dto, String otpCode) {
        String email = dto.getEmail().trim().toLowerCase();
        String phone = dto.getPhone().trim();

        // 1. Verify OTP first
        java.util.Optional<CustomerOtp> otpOptional = customerOtpRepository.findByEmail(email);
        if (otpOptional.isEmpty()) {
            throw new RuntimeException("No registration session found for this email.");
        }
        CustomerOtp customerOtp = otpOptional.get();

        if (!customerOtp.getOtpCode().equals(otpCode)) {
            throw new RuntimeException("Invalid OTP code.");
        }

        if (customerOtp.getExpiryTime().isBefore(java.time.LocalDateTime.now())) {
            throw new RuntimeException("OTP code has expired.");
        }

        // 2. Final check on duplicates
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException("Email already registered as a customer");
        }

        // 3. Create and Save Customer
        Customer customer = new Customer();
        customer.setFullName(dto.getFullName());
        customer.setEmail(email);
        customer.setPhone(phone);
        customer.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        customer.setCountry(dto.getCountry());
        customer.setCity(dto.getCity());
        customer.setPreferredLanguage(dto.getPreferredLanguage());
        customer.setStatus(CustomerStatus.ACTIVE);

        customer = customerRepository.save(customer);

        // 4. Create shadow User entity
        com.chefsystem.admin.entity.User shadowUser = new com.chefsystem.admin.entity.User();
        shadowUser.setEmail(email);
        shadowUser.setFullName(dto.getFullName());
        shadowUser.setPassword(customer.getPasswordHash());
        shadowUser.setRole(com.chefsystem.admin.entity.User.Role.CUSTOMER);
        shadowUser.setPhoneNumber(phone);
        shadowUser.setEnabled(true);
        userRepository.save(shadowUser);

        // 5. Cleanup OTP
        customerOtpRepository.delete(customerOtp);

        return customer;
    }

    @Override
    @Transactional
    public void verifyOtp(String email, String otp) {
        // Handled by completeRegistration
    }

    @Override
    @Transactional
    public void initiateForgotPassword(String email) {
        if (!customerRepository.findByEmail(email).isPresent()) {
            throw new RuntimeException("Customer not found");
        }

        // Ensure shadow user exists
        java.util.Optional<com.chefsystem.admin.entity.User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            Customer c = customerRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Customer not found"));
            com.chefsystem.admin.entity.User u = new com.chefsystem.admin.entity.User();
            u.setEmail(c.getEmail());
            u.setFullName(c.getFullName());
            u.setPassword(c.getPasswordHash());
            u.setRole(com.chefsystem.admin.entity.User.Role.CUSTOMER);
            u.setEnabled(true);
            userRepository.save(u);
        }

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

        // Sync with Shadow User entity - using explicit block to avoid lambda issues
        java.util.Optional<com.chefsystem.admin.entity.User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            com.chefsystem.admin.entity.User user = userOpt.get();
            user.setPassword(encodedPassword);
            user.setLastPasswordChange(java.time.LocalDateTime.now());
            userRepository.save(user);
        }

        otpService.markOtpAsUsed(email, otp, com.chefsystem.entity.Otp.OtpPurpose.PASSWORD_RESET);
        log.info("Password reset for: " + email);
    }

    @Override
    @Transactional
    public void resendOtp(String email) {
        initiateRegistration(email, "");
    }
}
