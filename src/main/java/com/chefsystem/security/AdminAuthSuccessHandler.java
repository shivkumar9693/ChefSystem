package com.chefsystem.security;

import com.chefsystem.entity.AuthEventType;
import com.chefsystem.entity.OtpPurpose;
import com.chefsystem.service.AdminAccountService;
import com.chefsystem.service.AuditService;
import com.chefsystem.service.MailService;
import com.chefsystem.service.OtpService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminAuthSuccessHandler implements AuthenticationSuccessHandler {

  public static final String SESSION_2FA_EMAIL = "ADMIN_2FA_EMAIL";
  public static final String SESSION_2FA_VERIFIED = "ADMIN_2FA_VERIFIED";

  private final AdminAccountService adminAccountService;
  private final OtpService otpService;
  private final MailService mailService;
  private final AuditService auditService;

  @Override
  public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
      Authentication authentication)
      throws IOException, ServletException {
    AdminUserDetails principal = (AdminUserDetails) authentication.getPrincipal();
    String email = principal.getUsername();

    // Record session/device/audit baseline
    String sessionId = request.getSession(true).getId();
    adminAccountService.onLoginSuccess(principal.getAdminUser(), request, sessionId);

    // FR-ADM-AUTH-05: optional 2FA
    if (principal.getAdminUser().isTwoFactorEnabled()) {
      // Create and send OTP, then require explicit verification step.
      String otp = otpService.issueOtp(principal.getAdminUser(), OtpPurpose.TWO_FACTOR);
      String htmlBody = com.chefsystem.util.EmailTemplates.getOtpTemplate("Admin", otp,
          "admin login");
      mailService.sendHtml(email, "ChefSystem Admin Login OTP", htmlBody);
      auditService.log(principal.getAdminUser(), email, AuthEventType.TWO_FACTOR_OTP_SENT, "2FA OTP sent.", request,
          sessionId);

      // Temporarily store who is pending 2FA; we'll clear SecurityContext by
      // redirecting through a controller that re-authenticates.
      HttpSession session = request.getSession(true);
      session.setAttribute(SESSION_2FA_EMAIL, email);
      session.setAttribute(SESSION_2FA_VERIFIED, Boolean.FALSE);

      response.sendRedirect("/admin/2fa");
      return;
    }

    response.sendRedirect("/admin");
  }
}
