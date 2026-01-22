package com.chefsystem.service;

import com.chefsystem.entity.AdminUser;
import com.chefsystem.entity.AuthEventType;
import jakarta.servlet.http.HttpServletRequest;

public interface AuditService {
  void log(AdminUser adminUser, String email, AuthEventType type, String details, HttpServletRequest request, String sessionId);
}

