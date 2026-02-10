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
        // Essential Database Migrations/Fixes
        /*
         * try {
         * jdbcTemplate.
         * execute("ALTER TABLE otp_codes MODIFY COLUMN purpose VARCHAR(50)");
         * } catch (Exception ignored) {
         * }
         * 
         * try {
         * jdbcTemplate.execute(
         * "ALTER TABLE bookings MODIFY COLUMN status ENUM('PENDING','ACCEPTED','REJECTED','CANCELLED','IN_PROGRESS','COMPLETED') NOT NULL"
         * );
         * } catch (Exception ignored) {
         * }
         */

        // Seed or Update Super Admin
        AdminUser admin = adminUserRepository.findByEmailIgnoreCase(adminEmail)
                .orElseGet(() -> {
                    AdminUser newUser = new AdminUser();
                    newUser.setEmail(adminEmail);
                    newUser.setCreatedAt(Instant.now());
                    newUser.setRoles(Collections.singleton(AdminRole.SUPER_ADMIN));
                    newUser.setFailedLoginAttempts(0);
                    newUser.setTwoFactorEnabled(true);
                    return newUser;
                });

        // SMART PASSWORD UPDATE: Only update if it's the default '12345' or brand new
        boolean isNew = admin.getId() == null;
        boolean isDefault = !isNew && passwordEncoder.matches("12345", admin.getPasswordHash());

        if (isNew || isDefault) {
            String encodedPassword = passwordEncoder.encode(adminPassword);
            admin.setPasswordHash(encodedPassword);

            // Sync with Shadow User (Legacy/Admin Auth Module)
            com.chefsystem.admin.entity.User shadowUser = userRepository.findByEmail(adminEmail)
                    .orElseGet(() -> {
                        com.chefsystem.admin.entity.User newUser = new com.chefsystem.admin.entity.User();
                        newUser.setEmail(adminEmail);
                        newUser.setFullName("Super Admin");
                        newUser.setRole(com.chefsystem.admin.entity.User.Role.ADMIN);
                        newUser.setStatus(com.chefsystem.admin.entity.AccountStatus.ACTIVE);
                        return newUser;
                    });
            shadowUser.setPassword(encodedPassword);
            userRepository.save(shadowUser);
        }

        admin.setEnabled(true);
        admin.setUpdatedAt(Instant.now());
        adminUserRepository.save(admin);
    }
}
