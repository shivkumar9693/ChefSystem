package com.chefsystem.config;

import com.chefsystem.entity.AdminUser;
import com.chefsystem.entity.AdminRole;
import com.chefsystem.repository.AdminUserRepository;
import lombok.RequiredArgsConstructor;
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

    @Override
    public void run(String... args) throws Exception {
        String email = "admin@chefsystem.com";

        if (adminUserRepository.findByEmailIgnoreCase(email).isEmpty()) {
            System.out.println("🌱 Seeding Default Admin User...");

            AdminUser admin = new AdminUser();
            admin.setEmail(email);
            admin.setPasswordHash(passwordEncoder.encode("admin123"));
            admin.setEnabled(true);
            admin.setTwoFactorEnabled(false);
            admin.setCreatedAt(Instant.now());
            admin.setUpdatedAt(Instant.now());
            admin.setRoles(Collections.singleton(AdminRole.SUPER_ADMIN));

            adminUserRepository.save(admin);

            System.out.println("✅ Admin User Created: " + email + " / admin123");
        } else {
            System.out.println("ℹ️ Admin User already exists. Skipping password reset.");
        }
    }
}
