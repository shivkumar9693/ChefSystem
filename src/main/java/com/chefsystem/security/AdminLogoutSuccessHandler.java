package com.chefsystem.security;

import com.chefsystem.entity.AuthEventType;
import com.chefsystem.repository.AdminSessionRecordRepository;
import com.chefsystem.service.AuditService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminLogoutSuccessHandler implements LogoutSuccessHandler {

  private final AuditService auditService;
  private final AdminSessionRecordRepository adminSessionRecordRepository;

  @Override
  public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
      throws IOException, ServletException {
    String sessionId = request.getSession(false) != null ? request.getSession(false).getId() : null;

    if (authentication != null && authentication.getPrincipal() instanceof AdminUserDetails aud) {
      auditService.log(aud.getAdminUser(), aud.getUsername(), AuthEventType.LOGOUT, "Logout.", request, sessionId);
    }

    if (sessionId != null) {
      adminSessionRecordRepository.findBySessionId(sessionId).ifPresent(sr -> {
        sr.setActive(false);
        sr.setEndedAt(Instant.now());
        adminSessionRecordRepository.save(sr);
      });
    }

    response.sendRedirect("/admin/login?logout=1");
  }
}

