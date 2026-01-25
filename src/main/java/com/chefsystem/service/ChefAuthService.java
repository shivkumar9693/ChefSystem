package com.chefsystem.service;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefOtp;
import com.chefsystem.entity.ChefStatus;
import com.chefsystem.repository.ChefOtpRepository;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.CustomerRepository;
import com.chefsystem.repository.AdminUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class ChefAuthService {

    private final ChefAccountRepository chefRepository;
    private final CustomerRepository customerRepository;
    private final AdminUserRepository adminUserRepository;
    private final ChefOtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final com.chefsystem.admin.repository.UserRepository adminUserRepositoryLegacy;
    private final com.chefsystem.admin.repository.ChefRepository adminChefRepository;
    private final MailService mailService;
    private final OtpService otpService;

    public void initiateForgotPassword(String email) {
        chefRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RuntimeException("Chef account not found"));
        otpService.generatePasswordResetOtp(email);
    }

    @Transactional
    public void resetPassword(String email, String otp, String newPassword) {
        com.chefsystem.entity.ChefAccount chef = chefRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RuntimeException("Chef account not found"));

        if (!otpService.validateOtp(email, otp, com.chefsystem.entity.Otp.OtpPurpose.PASSWORD_RESET)) {
            throw new RuntimeException("Invalid or expired OTP");
        }

        String encodedPassword = passwordEncoder.encode(newPassword);
        chef.setPasswordHash(encodedPassword);
        chefRepository.save(chef);

        // Sync with Shadow User entity
        adminUserRepositoryLegacy.findByEmail(email).ifPresent(user -> {
            user.setPassword(encodedPassword);
            user.setLastPasswordChange(LocalDateTime.now());
            adminUserRepositoryLegacy.save(user);
        });

        otpService.markOtpAsUsed(email, otp, com.chefsystem.entity.Otp.OtpPurpose.PASSWORD_RESET);
    }

    @Transactional
    public void initiateRegistration(String email, String phone) {
        email = email.trim().toLowerCase();
        phone = phone.trim();

        if (chefRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException("Email already registered as a chef");
        }
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException("This email is already registered as a customer");
        }
        if (adminUserRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException("This email is already registered as an admin");
        }
        if (chefRepository.existsByPhone(phone)) {
            throw new RuntimeException("Phone number already registered with another chef");
        }
        if (customerRepository.existsByPhone(phone)) {
            throw new RuntimeException("Phone number already registered with a customer");
        }

        // Generate OTP
        String otp = String.format("%06d", new Random().nextInt(999999));

        // Save OTP
        ChefOtp chefOtp = new ChefOtp();
        chefOtp.setContactTarget(email);
        chefOtp.setOtpCode(otp);
        chefOtp.setExpiryTime(LocalDateTime.now().plusMinutes(10));

        // Clear previous OTPs for this target
        otpRepository.deleteByContactTarget(email);
        otpRepository.save(chefOtp);

        // Send actual email
        sendOtpEmail(email, otp);
    }

    private void sendOtpEmail(String email, String otp) {
        String htmlBody = com.chefsystem.util.EmailTemplates.getOtpTemplate("Chef", otp, "registration");
        mailService.sendHtml(email, "ChefSystem - Verification Code", htmlBody);
    }

    @Transactional
    public ChefAccount verifyOtpAndCreateAccount(String email, String otp, String fullName, String password,
            String city, String country, String language) {
        ChefOtp chefOtp = otpRepository.findByContactTargetAndOtpCode(email, otp)
                .orElseThrow(() -> new RuntimeException("Invalid OTP"));

        if (chefOtp.getExpiryTime().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP Expired");
        }

        email = email.trim().toLowerCase();
        if (chefRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException("Email already registered as a chef");
        }
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException("This email is already registered as a customer");
        }
        if (adminUserRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException("This email is already registered as an admin");
        }

        ChefAccount chef = new ChefAccount();
        chef.setEmail(email);
        chef.setFullName(fullName);
        chef.setPasswordHash(passwordEncoder.encode(password));
        chef.setPhone("TMP-" + System.currentTimeMillis());
        chef.setCity(city);
        chef.setCountry(country);
        chef.setPreferredLanguage(language);
        chef.setAccountStatus(ChefStatus.VERIFIED);

        otpRepository.delete(chefOtp);

        ChefAccount saved = chefRepository.save(chef);
        syncToAdmin(saved);
        return saved;
    }

    private void syncToAdmin(ChefAccount chefAccount) {
        // 1. Ensure User exists in Admin context
        com.chefsystem.admin.entity.User adminUser = adminUserRepositoryLegacy.findByEmail(chefAccount.getEmail())
                .orElseGet(() -> {
                    com.chefsystem.admin.entity.User u = new com.chefsystem.admin.entity.User();
                    u.setEmail(chefAccount.getEmail());
                    u.setPassword(chefAccount.getPasswordHash());
                    u.setFullName(chefAccount.getFullName());
                    u.setRole(com.chefsystem.admin.entity.User.Role.CHEF);
                    u.setEnabled(false); // Admin must approve
                    return adminUserRepositoryLegacy.save(u);
                });

        // 2. Ensure Chef record exists in Admin context
        com.chefsystem.admin.entity.Chef adminChef = adminChefRepository.findByUserId(adminUser.getId());
        if (adminChef == null) {
            adminChef = new com.chefsystem.admin.entity.Chef();
            adminChef.setUser(adminUser);
            adminChef.setStatus(com.chefsystem.admin.entity.ChefStatus.PENDING);
        }

        // 3. Sync details (Location from city/country)
        adminChef.setLocation(chefAccount.getCity() + ", " + chefAccount.getCountry());

        adminChefRepository.save(adminChef);
    }
}
