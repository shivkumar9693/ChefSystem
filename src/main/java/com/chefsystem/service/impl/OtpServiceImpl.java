package com.chefsystem.service.impl;

import com.chefsystem.entity.Otp;
import com.chefsystem.admin.entity.User;
import com.chefsystem.repository.OtpRepository;
import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.service.OtpService;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

  private final OtpRepository otpRepository;
  private final UserRepository userRepository;
  private final JavaMailSender mailSender;

  private static final int OTP_LENGTH = 6;
  private static final int OTP_EXPIRY_MINUTES = 10;

  @Override
  @Transactional
  public void generatePasswordResetOtp(String email) {
    email = email.trim();
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new RuntimeException("User not found"));

    // Invalidate previous OTPs
    invalidateUserOtps(user, Otp.OtpPurpose.PASSWORD_RESET);

    // Generate new OTP
    String otpCode = generateOtpCode();

    Otp otp = new Otp();
    otp.setUser(user);
    otp.setOtpCode(otpCode);
    otp.setPurpose(Otp.OtpPurpose.PASSWORD_RESET);
    otp.setIsUsed(false);
    otp.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));

    otpRepository.save(otp);

    // Send OTP via email
    sendOtpEmail(user.getEmail(), otpCode);
  }

  @Override
  public boolean validateOtp(String email, String otpCode, Otp.OtpPurpose purpose) {
    if (email != null)
      email = email.trim();
    if (otpCode != null)
      otpCode = otpCode.trim();

    System.out.println("DEBUG: Validating OTP for " + email + " code=" + otpCode + " purpose=" + purpose);

    User user = userRepository.findByEmail(email).orElse(null);
    if (user == null) {
      System.out.println("DEBUG: User not found for email: " + email);
      return false;
    }
    System.out.println("DEBUG: User found ID=" + user.getId());

    var otpOpt = otpRepository
        .findByUserAndOtpCodeAndPurposeAndIsUsedFalse(user, otpCode, purpose);

    if (otpOpt.isEmpty()) {
      System.out.println("DEBUG: No matching active OTP found in DB");
      // Provide hint if any OTP exists but is used or wrong purpose?
      return false;
    }

    Otp otp = otpOpt.get();
    boolean isValid = otp.isValid();
    System.out.println("DEBUG: OTP record found. Expired=" + otp.isExpired() + " Valid=" + isValid);
    System.out.println("DEBUG: ExpiresAt=" + otp.getExpiresAt() + " Now=" + LocalDateTime.now());

    return isValid;
  }

  @Override
  @Transactional
  public void markOtpAsUsed(String email, String otpCode, Otp.OtpPurpose purpose) {
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new RuntimeException("User not found"));

    Otp otp = otpRepository
        .findByUserAndOtpCodeAndPurposeAndIsUsedFalse(user, otpCode, purpose)
        .orElseThrow(() -> new RuntimeException("Invalid OTP"));

    otp.setIsUsed(true);
    otpRepository.save(otp);
  }

  @Override
  @Transactional
  public void invalidateUserOtps(User user, Otp.OtpPurpose purpose) {
    otpRepository.invalidateAllUserOtps(user, purpose);
  }

  @Override
  @Transactional
  @Scheduled(cron = "0 0 * * * *") // Run every hour
  public void cleanupExpiredOtps() {
    otpRepository.deleteExpiredOtps(LocalDateTime.now());
  }

  /**
   * Issue OTP for AdminUser (backward compatibility with existing admin auth)
   */
  @Override
  @Transactional
  public String issueOtp(com.chefsystem.entity.AdminUser adminUser, com.chefsystem.entity.OtpPurpose purpose) {
    // Convert AdminUser to User for OTP storage
    // Note: This assumes AdminUser has an associated User entity or we store by
    // email
    // For now, we'll use email as the key
    String email = adminUser.getEmail();

    // Generate OTP code
    String otpCode = generateOtpCode();

    // Find or create User entity (OTP system uses User entity)
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new RuntimeException("User not found for email: " + email));

    // Convert OtpPurpose to Otp.OtpPurpose
    Otp.OtpPurpose otpPurpose = convertOtpPurpose(purpose);

    // Invalidate previous OTPs
    invalidateUserOtps(user, otpPurpose);

    // Create and save new OTP
    Otp otp = new Otp();
    otp.setUser(user);
    otp.setOtpCode(otpCode);
    otp.setPurpose(otpPurpose);
    otp.setIsUsed(false);
    otp.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));

    otpRepository.save(otp);

    return otpCode;
  }

  /**
   * Verify OTP for AdminUser and throw if invalid
   */
  @Override
  @Transactional
  public void verifyLatestOrThrow(com.chefsystem.entity.AdminUser adminUser,
      com.chefsystem.entity.OtpPurpose purpose,
      String otpCode) {
    String email = adminUser.getEmail();
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new RuntimeException("User not found"));

    Otp.OtpPurpose otpPurpose = convertOtpPurpose(purpose);

    Otp otp = otpRepository
        .findByUserAndOtpCodeAndPurposeAndIsUsedFalse(user, otpCode, otpPurpose)
        .orElseThrow(() -> new RuntimeException("Invalid or expired OTP"));

    if (!otp.isValid()) {
      throw new RuntimeException("OTP has expired");
    }

    // Mark as used
    otp.setIsUsed(true);
    otpRepository.save(otp);
  }

  /**
   * Convert old OtpPurpose enum to new Otp.OtpPurpose enum
   */
  private Otp.OtpPurpose convertOtpPurpose(com.chefsystem.entity.OtpPurpose oldPurpose) {
    return switch (oldPurpose) {
      case PASSWORD_RESET -> Otp.OtpPurpose.PASSWORD_RESET;
      case TWO_FACTOR -> Otp.OtpPurpose.TWO_FACTOR_AUTH;
    };
  }

  /**
   * Generate random 6-digit OTP code
   */
  private String generateOtpCode() {
    SecureRandom random = new SecureRandom();
    int otp = 100000 + random.nextInt(900000);
    return String.valueOf(otp);
  }

  /**
   * Send OTP via email
   */
  private void sendOtpEmail(String email, String otpCode) {
    // DEV LOG: Print OTP to console for testing without SMTP
    System.out.println("==========================================");
    System.out.println("GENERATED OTP FOR " + email + ": " + otpCode);
    System.out.println("==========================================");

    try {
      SimpleMailMessage message = new SimpleMailMessage();
      message.setTo(email);
      message.setSubject("ChefSystem - Password Reset OTP");
      message.setText(String.format(
          "Your password reset OTP is: %s\n\n" +
              "This code will expire in %d minutes.\n\n" +
              "If you didn't request this, please ignore this email.\n\n" +
              "Best regards,\n" +
              "ChefSystem Team",
          otpCode,
          OTP_EXPIRY_MINUTES));

      mailSender.send(message);
    } catch (Exception e) {
      // Log error but allow flow to continue so developer can use console OTP
      System.err.println("Failed to send OTP email (SMTP not configured?): " + e.getMessage());
      // throw new RuntimeException("Failed to send OTP email", e); // Commented out
      // for dev mode
    }
  }
}
