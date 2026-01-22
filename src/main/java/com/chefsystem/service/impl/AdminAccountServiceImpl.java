package com.chefsystem.service.impl;

import com.chefsystem.config.AppProperties;
import com.chefsystem.entity.AdminLoginDevice;
import com.chefsystem.entity.AdminSessionRecord;
import com.chefsystem.entity.AdminUser;
import com.chefsystem.entity.AuthEventType;
import com.chefsystem.entity.OtpPurpose;
import com.chefsystem.exception.BadRequestException;
import com.chefsystem.exception.NotFoundException;
import com.chefsystem.repository.AdminLoginDeviceRepository;
import com.chefsystem.repository.AdminSessionRecordRepository;
import com.chefsystem.repository.AdminUserRepository;
import com.chefsystem.service.AdminAccountService;
import com.chefsystem.service.AuditService;
import com.chefsystem.service.OtpService;
import com.chefsystem.service.PasswordPolicyService;
import com.chefsystem.util.HashingUtil;
import com.chefsystem.util.RequestUtil;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAccountServiceImpl implements AdminAccountService {

  private final AdminUserRepository adminUserRepository;
  private final AdminSessionRecordRepository adminSessionRecordRepository;
  private final AdminLoginDeviceRepository adminLoginDeviceRepository;
  private final PasswordEncoder passwordEncoder;
  private final PasswordPolicyService passwordPolicyService;
  private final OtpService otpService;
  private final AuditService auditService;
  private final AppProperties props;

  public AdminAccountServiceImpl(
      AdminUserRepository adminUserRepository,
      AdminSessionRecordRepository adminSessionRecordRepository,
      AdminLoginDeviceRepository adminLoginDeviceRepository,
      @Lazy PasswordEncoder passwordEncoder,
      PasswordPolicyService passwordPolicyService,
      OtpService otpService,
      AuditService auditService,
      AppProperties props) {
    this.adminUserRepository = adminUserRepository;
    this.adminSessionRecordRepository = adminSessionRecordRepository;
    this.adminLoginDeviceRepository = adminLoginDeviceRepository;
    this.passwordEncoder = passwordEncoder;
    this.passwordPolicyService = passwordPolicyService;
    this.otpService = otpService;
    this.auditService = auditService;
    this.props = props;
  }

  @Override
  public AdminUser getByEmailOrThrow(String email) {
    return adminUserRepository.findByEmailIgnoreCase(email)
        .orElseThrow(() -> new NotFoundException("Admin account not found."));
  }

  @Override
  public boolean shouldShowCaptcha(String email) {
    return adminUserRepository.findByEmailIgnoreCase(email)
        .map(u -> u.getFailedLoginAttempts() >= props.getSecurity().getLogin().getCaptchaThreshold())
        .orElse(false);
  }

  @Override
  @Transactional
  public void onLoginSuccess(AdminUser adminUser, HttpServletRequest request, String sessionId) {
    // FR-ADM-AUTH-06: create/manage sessions; FR-ADM-AUTH-12/13: log IP/device;
    // FR-ADM-AUTH-18: audit trail
    adminUser.setFailedLoginAttempts(0);
    adminUser.setLastFailedLoginAt(null);
    adminUser.setLockedUntil(null);
    adminUser.setUpdatedAt(Instant.now());
    adminUserRepository.save(adminUser);

    String ip = request == null ? null : RequestUtil.clientIp(request);
    String ua = request == null ? null : RequestUtil.userAgent(request);

    AdminSessionRecord sr = adminSessionRecordRepository.findBySessionId(sessionId).orElse(null);
    if (sr == null) {
      sr = new AdminSessionRecord();
      sr.setAdminUser(adminUser);
      sr.setSessionId(sessionId);
    }
    sr.setIpAddress(ip);
    sr.setUserAgent(ua);
    sr.setLastSeenAt(Instant.now());
    sr.setActive(true);
    adminSessionRecordRepository.save(sr);

    String deviceHash = HashingUtil.sha256Hex(adminUser.getEmail().toLowerCase() + "|" + (ua == null ? "" : ua));
    AdminLoginDevice device = adminLoginDeviceRepository.findByAdminUserAndDeviceHash(adminUser, deviceHash)
        .orElse(null);
    if (device == null) {
      device = new AdminLoginDevice();
      device.setAdminUser(adminUser);
      device.setDeviceHash(deviceHash);
      device.setFirstSeenAt(Instant.now());
    }
    device.setIpAddress(ip);
    device.setUserAgent(ua);
    device.setLastSeenAt(Instant.now());
    adminLoginDeviceRepository.save(device);

    auditService.log(adminUser, adminUser.getEmail(), AuthEventType.LOGIN_SUCCESS, "Login successful.", request,
        sessionId);
  }

  @Override
  @Transactional
  public LoginFailureResult onLoginFailure(String email, HttpServletRequest request) {
    // FR-ADM-AUTH-09: failed attempt limit + lock; FR-ADM-AUTH-10: lock
    // notification via audit + email in controller handler
    AdminUser user = adminUserRepository.findByEmailIgnoreCase(email).orElse(null);
    if (user == null) {
      auditService.log(null, email, AuthEventType.LOGIN_FAILED, "Login failed: unknown email.", request, null);
      return LoginFailureResult.UNKNOWN_EMAIL;
    }

    if (user.isLockedNow()) {
      auditService.log(user, user.getEmail(), AuthEventType.LOGIN_FAILED, "Login failed: account locked.", request,
          null);
      return LoginFailureResult.ACCOUNT_LOCKED;
    }

    user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
    user.setLastFailedLoginAt(Instant.now());
    user.setUpdatedAt(Instant.now());

    if (user.getFailedLoginAttempts() >= props.getSecurity().getLogin().getMaxFailedAttempts()) {
      user.setLockedUntil(Instant.now().plusSeconds(props.getSecurity().getLogin().getLockMinutes() * 60L));
      auditService.log(user, user.getEmail(), AuthEventType.ACCOUNT_LOCKED,
          "Account locked due to too many failed login attempts.", request, null);
      adminUserRepository.save(user);
      return LoginFailureResult.ACCOUNT_LOCKED;
    } else {
      auditService.log(user, user.getEmail(), AuthEventType.LOGIN_FAILED,
          "Login failed: invalid credentials.", request, null);
    }

    adminUserRepository.save(user);
    return LoginFailureResult.INVALID_CREDENTIALS;
  }

  @Override
  @Transactional
  public void resetPasswordWithOtp(String email, String otp, String newPassword, HttpServletRequest request) {
    AdminUser user = getByEmailOrThrow(email);
    passwordPolicyService.validateOrThrow(newPassword); // FR-ADM-AUTH-17
    otpService.verifyLatestOrThrow(user, OtpPurpose.PASSWORD_RESET, otp); // FR-ADM-AUTH-04
    user.setPasswordHash(passwordEncoder.encode(newPassword)); // FR-ADM-AUTH-03
    user.setUpdatedAt(Instant.now());
    user.setFailedLoginAttempts(0);
    user.setLockedUntil(null);
    adminUserRepository.save(user);
    auditService.log(user, user.getEmail(), AuthEventType.PASSWORD_RESET_COMPLETED, "Password reset completed.",
        request, null);
  }
}
