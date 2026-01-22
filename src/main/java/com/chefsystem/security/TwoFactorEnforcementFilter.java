package com.chefsystem.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * FR-ADM-AUTH-05: Enforces 2FA for admins that have it enabled, by requiring an
 * OTP verification step.
 */
@Component
public class TwoFactorEnforcementFilter extends OncePerRequestFilter {

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof AdminUserDetails aud) {
      if (aud.getAdminUser().isTwoFactorEnabled()) {
        HttpSession session = request.getSession(false);
        boolean verified = session != null
            && Boolean.TRUE.equals(session.getAttribute(AdminAuthSuccessHandler.SESSION_2FA_VERIFIED));
        String path = request.getRequestURI();
        boolean allowed = path.equals("/admin/2fa") || path.equals("/admin/logout") ||
            path.equals("/favicon.ico") || path.startsWith("/assets/") ||
            path.startsWith("/css/") || path.startsWith("/js/") ||
            path.startsWith("/images/");

        if (!verified && !allowed) {
          response.sendRedirect("/admin/2fa");
          return;
        }
      }
    }
    filterChain.doFilter(request, response);
  }
}
