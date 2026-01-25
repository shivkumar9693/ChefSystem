package com.chefsystem.config;

import com.chefsystem.entity.AdminUser;
import com.chefsystem.entity.AdminRole;
import com.chefsystem.repository.AdminUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collections;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final com.chefsystem.admin.repository.UserRepository userRepository;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @Value("${app.seed.superAdminEmail}")
    private String adminEmail;

    @Value("${app.seed.superAdminPassword}")
    private String adminPassword;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("🔧 DataSeeder Running...");

        // FIX: Manually ensure the purpose column is large enough
        try {
            jdbcTemplate.execute("ALTER TABLE otp_codes MODIFY COLUMN purpose VARCHAR(50)");
            System.out.println("✅ Database Fix: Expanded 'purpose' column in 'otp_codes'");
        } catch (Exception e) {
            System.out.println("ℹ️ Skip DB Fix: MySql alter failed or not needed - " + e.getMessage());
        }

        // Check if a Super Admin already exists in the database
        long superAdminCount = adminUserRepository.findAll().stream()
                .filter(u -> u.getRoles().contains(AdminRole.SUPER_ADMIN))
                .count();

        if (superAdminCount > 0) {
            System.out.println("✅ Super Admin(s) already exist. Skipping seed to protect manual changes.");
            return;
        }

        System.out.println("🌱 No Super Admin found. Seeding from config: Email='" + adminEmail + "'");

        // 1. Create the Configured Super Admin
        AdminUser admin = new AdminUser();
        admin.setEmail(adminEmail);
        admin.setCreatedAt(Instant.now());

        String encodedPassword = passwordEncoder.encode(adminPassword);
        admin.setPasswordHash(encodedPassword);
        admin.setEnabled(true);
        admin.setTwoFactorEnabled(true);

        // Reset Security Lockouts
        admin.setFailedLoginAttempts(0);
        admin.setLockedUntil(null);

        admin.setUpdatedAt(Instant.now());
        admin.setRoles(Collections.singleton(AdminRole.SUPER_ADMIN));

        adminUserRepository.save(admin);
        System.out.println("✅ Super Admin Seeded Successfully: " + adminEmail);

        // 1.5 Ensure Shadow 'User' Entity exists for OTP foreign key requirement
        com.chefsystem.admin.entity.User shadowUser = userRepository.findByEmail(adminEmail)
                .orElseGet(() -> {
                    System.out.println("🌱 Creating shadow User entity for OTP support...");
                    com.chefsystem.admin.entity.User newUser = new com.chefsystem.admin.entity.User();
                    newUser.setEmail(adminEmail);
                    newUser.setFullName("Super Admin");
                    newUser.setRole(com.chefsystem.admin.entity.User.Role.ADMIN);
                    newUser.setStatus(com.chefsystem.admin.entity.AccountStatus.ACTIVE);
                    return newUser;
                });

        shadowUser.setPassword(encodedPassword);
        userRepository.save(shadowUser);
        System.out.println("✅ Shadow User Synced for OTP: " + adminEmail);
    }
}
