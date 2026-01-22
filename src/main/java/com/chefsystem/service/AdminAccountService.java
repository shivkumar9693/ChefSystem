package com.chefsystem.service;

import com.chefsystem.entity.AdminUser;
import jakarta.servlet.http.HttpServletRequest;

public interface AdminAccountService {
  AdminUser getByEmailOrThrow(String email);

  boolean shouldShowCaptcha(String email);

  void onLoginSuccess(AdminUser adminUser, HttpServletRequest request, String sessionId);

  LoginFailureResult onLoginFailure(String email, HttpServletRequest request);

  void resetPasswordWithOtp(String email, String otp, String newPassword, HttpServletRequest request);

  enum LoginFailureResult {
    UNKNOWN_EMAIL,
    INVALID_CREDENTIALS,
    ACCOUNT_LOCKED
  }
}

