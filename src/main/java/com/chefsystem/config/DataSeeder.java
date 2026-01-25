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

    @Value("${app.seed.superAdminEmail}")
    private String adminEmail;

    @Value("${app.seed.superAdminPassword}")
    private String adminPassword;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("🔧 DataSeeder Config: Email='" + adminEmail + "'");

        // 1. Ensure the Configured Super Admin Exists & is Synced
        AdminUser admin = adminUserRepository.findByEmailIgnoreCase(adminEmail)
                .orElseGet(() -> {
                    System.out.println("🌱 Creating new Super Admin...");
                    AdminUser newAdmin = new AdminUser();
                    newAdmin.setEmail(adminEmail);
                    newAdmin.setCreatedAt(Instant.now());
                    return newAdmin;
                });

        String encodedPassword = passwordEncoder.encode(adminPassword);
        admin.setPasswordHash(encodedPassword);
        admin.setEnabled(true);
        admin.setTwoFactorEnabled(true); // Enforce 2FA

        // Reset Security Lockouts
        admin.setFailedLoginAttempts(0);
        admin.setLockedUntil(null);

        admin.setUpdatedAt(Instant.now());
        admin.setRoles(Collections.singleton(AdminRole.SUPER_ADMIN));

        adminUserRepository.save(admin);
        System.out.println("✅ Super Admin Synced Successfully: " + adminEmail);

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
        // Always sync password for the shadow user too
        shadowUser.setPassword(encodedPassword);
        userRepository.save(shadowUser);
        System.out.println("✅ Shadow User Synced for OTP: " + adminEmail);

        // 2. Cleanup: Remove any OTHER Super Admins that no longer match the config
        adminUserRepository.findAll().stream()
                .filter(u -> u.getRoles().contains(AdminRole.SUPER_ADMIN))
                .filter(u -> !u.getEmail().equalsIgnoreCase(adminEmail))
                .forEach(u -> {
                    System.out.println("🗑️ Removing obsolete Super Admin: " + u.getEmail());
                    try {
                        adminUserRepository.delete(u);
                    } catch (Exception e) {
                        System.err.println("⚠️ Could not delete obsolete admin " + u.getEmail()
                                + " due to dependencies (e.g. Audit Logs). Please delete manually or clear audit logs.");
                    }
                });
    }
}
