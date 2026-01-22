package com.chefsystem.repository;

import com.chefsystem.entity.AdminOtp;
import com.chefsystem.entity.AdminUser;
import com.chefsystem.entity.OtpPurpose;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminOtpRepository extends JpaRepository<AdminOtp, Long> {
  List<AdminOtp> findByAdminUserAndPurposeAndConsumedAtIsNullOrderByIssuedAtDesc(AdminUser adminUser, OtpPurpose purpose);
  Optional<AdminOtp> findTopByAdminUserAndPurposeAndConsumedAtIsNullOrderByIssuedAtDesc(AdminUser adminUser, OtpPurpose purpose);
  long deleteByExpiresAtBefore(Instant cutoff);
}

