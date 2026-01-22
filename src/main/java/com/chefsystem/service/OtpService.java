package com.chefsystem.service;

import com.chefsystem.entity.AdminUser;
import com.chefsystem.entity.OtpPurpose;

public interface OtpService {
  /**
   * Issues a new OTP (invalidates previous unconsumed OTPs by purpose via "latest wins").
   * Returns the raw OTP for delivery (email).
   */
  String issueOtp(AdminUser adminUser, OtpPurpose purpose);

  /**
   * Verifies and consumes the latest OTP for the given purpose.
   */
  void verifyLatestOrThrow(AdminUser adminUser, OtpPurpose purpose, String otp);
}

