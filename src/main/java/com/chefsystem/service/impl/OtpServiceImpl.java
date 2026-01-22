package com.chefsystem.service.impl;

import com.chefsystem.config.AppProperties;
import com.chefsystem.entity.AdminOtp;
import com.chefsystem.entity.AdminUser;
import com.chefsystem.entity.OtpPurpose;
import com.chefsystem.exception.BadRequestException;
import com.chefsystem.repository.AdminOtpRepository;
import com.chefsystem.service.OtpService;
import java.security.SecureRandom;
import java.time.Instant;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OtpServiceImpl implements OtpService {

  private static final SecureRandom RNG = new SecureRandom();

  private final AdminOtpRepository adminOtpRepository;
  private final PasswordEncoder passwordEncoder;
  private final AppProperties props;

  public OtpServiceImpl(AdminOtpRepository adminOtpRepository, @Lazy PasswordEncoder passwordEncoder,
      AppProperties props) {
    this.adminOtpRepository = adminOtpRepository;
    this.passwordEncoder = passwordEncoder;
    this.props = props;
  }

  @Override
  @Transactional
  public String issueOtp(AdminUser adminUser, OtpPurpose purpose) {
    String otp = generate6DigitOtp();

    AdminOtp record = new AdminOtp();
    record.setAdminUser(adminUser);
    record.setPurpose(purpose);
    record.setOtpHash(passwordEncoder.encode(otp));

    int ttl = switch (purpose) {
      case PASSWORD_RESET -> props.getOtp().getReset().getTtlMinutes();
      case TWO_FACTOR -> props.getOtp().getTwoFactor().getTtlMinutes();
    };
    record.setExpiresAt(Instant.now().plusSeconds(ttl * 60L));
    adminOtpRepository.save(record);
    return otp;
  }

  @Override
  @Transactional
  public void verifyLatestOrThrow(AdminUser adminUser, OtpPurpose purpose, String otp) {
    AdminOtp latest = adminOtpRepository
        .findTopByAdminUserAndPurposeAndConsumedAtIsNullOrderByIssuedAtDesc(adminUser, purpose)
        .orElseThrow(() -> new BadRequestException("OTP is invalid or expired."));

    latest.setAttempts(latest.getAttempts() + 1);

    if (latest.isExpired()) {
      adminOtpRepository.save(latest);
      throw new BadRequestException("OTP is expired. Please request a new one.");
    }

    if (!passwordEncoder.matches(otp, latest.getOtpHash())) {
      adminOtpRepository.save(latest);
      throw new BadRequestException("OTP is invalid.");
    }

    latest.setConsumedAt(Instant.now());
    adminOtpRepository.save(latest);
  }

  private static String generate6DigitOtp() {
    int val = RNG.nextInt(900_000) + 100_000;
    return Integer.toString(val);
  }
}
