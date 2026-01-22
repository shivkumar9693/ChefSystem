package com.chefsystem.service;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefOtp;
import com.chefsystem.entity.ChefStatus;
import com.chefsystem.repository.ChefOtpRepository;
import com.chefsystem.repository.ChefAccountRepository;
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
    private final ChefOtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final com.chefsystem.admin.repository.UserRepository adminUserRepository;
    private final com.chefsystem.admin.repository.ChefRepository adminChefRepository;

    @Transactional
    public void initiateRegistration(String email, String phone) {
        if (chefRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already registered");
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

        // In a real system, send email/SMS here
        System.out.println("DEBUG: OTP for " + email + " is " + otp);
    }

    @Transactional
    public ChefAccount verifyOtpAndCreateAccount(String email, String otp, String fullName, String password,
            String city, String country, String language) {
        ChefOtp chefOtp = otpRepository.findByContactTargetAndOtpCode(email, otp)
                .orElseThrow(() -> new RuntimeException("Invalid OTP"));

        if (chefOtp.getExpiryTime().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP Expired");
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
        com.chefsystem.admin.entity.User adminUser = adminUserRepository.findByEmail(chefAccount.getEmail())
                .orElseGet(() -> {
                    com.chefsystem.admin.entity.User u = new com.chefsystem.admin.entity.User();
                    u.setEmail(chefAccount.getEmail());
                    u.setPassword(chefAccount.getPasswordHash());
                    u.setFullName(chefAccount.getFullName());
                    u.setRole(com.chefsystem.admin.entity.User.Role.CHEF);
                    u.setEnabled(false); // Admin must approve
                    return adminUserRepository.save(u);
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
