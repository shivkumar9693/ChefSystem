package com.chefsystem.security;

import com.chefsystem.service.AdminAccountService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * FR-ADM-AUTH-20: CAPTCHA after repeated failures.
 * We use a simple server-generated arithmetic CAPTCHA (no third-party).
 */
@Component
public class CaptchaValidationFilter extends OncePerRequestFilter {

  public static final String SESSION_CAPTCHA_EXPECTED = "ADMIN_CAPTCHA_EXPECTED";

  private final AdminAccountService adminAccountService;

  public CaptchaValidationFilter(AdminAccountService adminAccountService) {
    this.adminAccountService = adminAccountService;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    if ("/admin/login".equals(request.getRequestURI()) && HttpMethod.POST.matches(request.getMethod())) {
      String email = request.getParameter("email");
      if (email != null && adminAccountService.shouldShowCaptcha(email)) {
        HttpSession session = request.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute(SESSION_CAPTCHA_EXPECTED);
        String answer = request.getParameter("captchaAnswer");
        if (expected == null || answer == null || !expected.equals(answer.trim())) {
          response.sendRedirect("/admin/login?error=captcha");
          return;
        }
      }
    }
    filterChain.doFilter(request, response);
  }
}

