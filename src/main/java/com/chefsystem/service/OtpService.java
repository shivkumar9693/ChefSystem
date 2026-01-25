package com.chefsystem.service;

import com.chefsystem.entity.Otp;
import com.chefsystem.admin.entity.User;

/**
 * Service for managing OTP generation and validation
 */
public interface OtpService {

  /**
   * Generate and send OTP for password reset
   */
  void generatePasswordResetOtp(String email);

  /**
   * Generate and send OTP for authenticated password change
   */
  void generatePasswordChangeOtp(String email);

  /**
   * Validate OTP code
   */
  boolean validateOtp(String email, String otpCode, Otp.OtpPurpose purpose);

  /**
   * Mark OTP as used
   */
  void markOtpAsUsed(String email, String otpCode, Otp.OtpPurpose purpose);

  /**
   * Invalidate all OTPs for a user and purpose
   */
  void invalidateUserOtps(User user, Otp.OtpPurpose purpose);

  /**
   * Issue OTP for AdminUser (for backward compatibility with existing admin auth)
   * 
   * @return the generated OTP code
   */
  String issueOtp(com.chefsystem.entity.AdminUser adminUser, com.chefsystem.entity.OtpPurpose purpose);

  /**
   * Verify and throw if OTP is invalid for AdminUser
   */
  void verifyLatestOrThrow(com.chefsystem.entity.AdminUser adminUser, com.chefsystem.entity.OtpPurpose purpose,
      String otpCode);

  /**
   * Clean up expired OTPs (scheduled task)
   */
  void cleanupExpiredOtps();
}
