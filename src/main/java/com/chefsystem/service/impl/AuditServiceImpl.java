package com.chefsystem.service.impl;

import com.chefsystem.entity.AdminUser;
import com.chefsystem.entity.AuthAuditLog;
import com.chefsystem.entity.AuthEventType;
import com.chefsystem.repository.AuthAuditLogRepository;
import com.chefsystem.service.AuditService;
import com.chefsystem.util.RequestUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

  private final AuthAuditLogRepository authAuditLogRepository;

  @Override
  public void log(AdminUser adminUser, String email, AuthEventType type, String details, HttpServletRequest request, String sessionId) {
    // FR-ADM-AUTH-18: audit trail of all authentication activities
    AuthAuditLog log = new AuthAuditLog();
    log.setAdminUser(adminUser);
    log.setEmail(email);
    log.setEventType(type);
    log.setDetails(details);
    log.setSessionId(sessionId);
    if (request != null) {
      log.setIpAddress(RequestUtil.clientIp(request));   // FR-ADM-AUTH-12
      log.setUserAgent(RequestUtil.userAgent(request));  // FR-ADM-AUTH-13
    }
    authAuditLogRepository.save(log);
  }
}

