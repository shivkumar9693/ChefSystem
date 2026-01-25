package com.chefsystem.security;

import com.chefsystem.entity.AdminUser;
import com.chefsystem.service.AdminAccountService;
import com.chefsystem.service.MailService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminAuthFailureHandler implements AuthenticationFailureHandler {

  private final AdminAccountService adminAccountService;
  private final MailService mailService;

  @Override
  public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
      org.springframework.security.core.AuthenticationException exception)
      throws IOException, ServletException {
    String email = request.getParameter("email");
    AdminAccountService.LoginFailureResult result = adminAccountService.onLoginFailure(email, request);

    // FR-ADM-AUTH-10: notify admin of account lock
    if (result == AdminAccountService.LoginFailureResult.ACCOUNT_LOCKED && email != null) {
      try {
        AdminUser user = adminAccountService.getByEmailOrThrow(email);
        if (user.isLockedNow()) {
          String htmlBody = com.chefsystem.util.EmailTemplates.getNotificationTemplate(
              "Account Locked",
              "Your admin account has been temporarily locked due to repeated failed login attempts. If this wasn't you, please reset your password immediately.",
              "Reset Password", "/admin/forgot-password");
          mailService.sendHtml(email, "ChefSystem Admin Account Locked", htmlBody);
        }
      } catch (Exception ignored) {
        // Do not leak whether email exists.
      }
      response.sendRedirect("/admin/login?error=locked");
      return;
    }

    boolean showCaptcha = email != null && adminAccountService.shouldShowCaptcha(email);
    String redirect = "/admin/login?error=bad";
    if (email != null)
      redirect += "&email=" + java.net.URLEncoder.encode(email, java.nio.charset.StandardCharsets.UTF_8);
    if (showCaptcha)
      redirect += "&captcha=1";
    response.sendRedirect(redirect);
  }
}
