package com.chefsystem.security;

import com.chefsystem.entity.AuthEventType;
import com.chefsystem.repository.AdminSessionRecordRepository;
import com.chefsystem.service.AuditService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationListener;
import org.springframework.security.core.session.SessionDestroyedEvent;
import org.springframework.stereotype.Component;

/**
 * Ensures sessions are ended in persistence even when they expire (FR-ADM-AUTH-07).
 */
@Component
@RequiredArgsConstructor
public class SessionDestroyedListener implements ApplicationListener<SessionDestroyedEvent> {

  private final AdminSessionRecordRepository adminSessionRecordRepository;
  private final AuditService auditService;

  @Override
  public void onApplicationEvent(SessionDestroyedEvent event) {
    String sessionId = event.getId();
    adminSessionRecordRepository.findBySessionId(sessionId).ifPresent(sr -> {
      sr.setActive(false);
      sr.setEndedAt(Instant.now());
      adminSessionRecordRepository.save(sr);
    });

    event.getSecurityContexts().forEach(ctx -> {
      if (ctx.getAuthentication() != null && ctx.getAuthentication().getPrincipal() instanceof AdminUserDetails aud) {
        auditService.log(aud.getAdminUser(), aud.getUsername(), AuthEventType.LOGOUT,
            "Session ended (expired or invalidated).", null, sessionId);
      }
    });
  }
}

