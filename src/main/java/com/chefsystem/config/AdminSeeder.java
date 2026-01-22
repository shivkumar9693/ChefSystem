package com.chefsystem.config;

import com.chefsystem.entity.AdminRole;
import com.chefsystem.entity.AdminUser;
import com.chefsystem.repository.AdminUserRepository;
import com.chefsystem.service.PasswordPolicyService;
import java.time.Instant;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements ApplicationRunner {

  private final AppProperties props;
  private final AdminUserRepository adminUserRepository;
  private final PasswordEncoder passwordEncoder;
  private final PasswordPolicyService passwordPolicyService;

  @Override
  public void run(ApplicationArguments args) {
    String email = props.getSeed().getSuperAdminEmail();
    String password = props.getSeed().getSuperAdminPassword();
    if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) return;

    if (adminUserRepository.existsByEmailIgnoreCase(email)) return;

    // Required to make the module runnable end-to-end: an admin must exist (precondition of FR-ADM-AUTH-01).
    passwordPolicyService.validateOrThrow(password);

    AdminUser admin = new AdminUser();
    admin.setEmail(email.trim().toLowerCase());
    admin.setPasswordHash(passwordEncoder.encode(password));
    admin.setEnabled(true);
    admin.setTwoFactorEnabled(false);
    admin.setRoles(Set.of(AdminRole.SUPER_ADMIN));
    admin.setCreatedAt(Instant.now());
    admin.setUpdatedAt(Instant.now());

    adminUserRepository.save(admin);
    log.warn("Seeded SUPER_ADMIN: {} (change SEED_SUPERADMIN_PASSWORD in env for production).", email);
  }
}

