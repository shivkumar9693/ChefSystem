package com.chefsystem.service.impl;

import com.chefsystem.entity.AuditLog;
import com.chefsystem.admin.entity.User;
import com.chefsystem.repository.AuditLogRepository;
import com.chefsystem.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional
    public void logAuthentication(User user, String eventType, AuditLog.EventStatus status,
            String description, HttpServletRequest request) {
        logEvent(user, eventType, AuditLog.EventCategory.AUTHENTICATION, status, description, request);
    }

    @Override
    @Transactional
    public void logAuthorization(User user, String eventType, AuditLog.EventStatus status,
            String description, HttpServletRequest request) {
        logEvent(user, eventType, AuditLog.EventCategory.AUTHORIZATION, status, description, request);
    }

    @Override
    @Transactional
    public void logDataAccess(User user, String eventType, AuditLog.EventStatus status,
            String description, HttpServletRequest request) {
        logEvent(user, eventType, AuditLog.EventCategory.DATA_ACCESS, status, description, request);
    }

    @Override
    @Transactional
    public void logDataModification(User user, String eventType, AuditLog.EventStatus status,
            String description, HttpServletRequest request) {
        logEvent(user, eventType, AuditLog.EventCategory.DATA_MODIFICATION, status, description, request);
    }

    @Override
    @Transactional
    public void logPayment(User user, String eventType, AuditLog.EventStatus status,
            String description, HttpServletRequest request) {
        logEvent(user, eventType, AuditLog.EventCategory.PAYMENT, status, description, request);
    }

    @Override
    @Transactional
    public void logSecurity(User user, String eventType, AuditLog.EventStatus status,
            String description, HttpServletRequest request) {
        logEvent(user, eventType, AuditLog.EventCategory.SECURITY, status, description, request);
    }

    @Override
    @Transactional
    public void logCompliance(User user, String eventType, AuditLog.EventStatus status,
            String description, HttpServletRequest request) {
        logEvent(user, eventType, AuditLog.EventCategory.COMPLIANCE, status, description, request);
    }

    @Override
    public Page<AuditLog> getUserAuditLogs(User user, Pageable pageable) {
        return auditLogRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    @Override
    public Page<AuditLog> getAuditLogsByCategory(AuditLog.EventCategory category, Pageable pageable) {
        return auditLogRepository.findByEventCategoryOrderByCreatedAtDesc(category, pageable);
    }

    /**
     * Internal method to create and save audit log
     */
    private void logEvent(User user, String eventType, AuditLog.EventCategory category,
            AuditLog.EventStatus status, String description, HttpServletRequest request) {
        AuditLog auditLog = new AuditLog();
        auditLog.setUser(user);
        auditLog.setEventType(eventType);
        auditLog.setEventCategory(category);
        auditLog.setStatus(status);
        auditLog.setEventDescription(description);

        if (request != null) {
            auditLog.setIpAddress(getClientIpAddress(request));
            auditLog.setUserAgent(request.getHeader("User-Agent"));
            auditLog.setRequestUri(request.getRequestURI());
        }

        auditLogRepository.save(auditLog);
    }

    /**
     * Extract client IP address from request
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String[] headers = {
                "X-Forwarded-For",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_X_FORWARDED_FOR",
                "HTTP_X_FORWARDED",
                "HTTP_X_CLUSTER_CLIENT_IP",
                "HTTP_CLIENT_IP",
                "HTTP_FORWARDED_FOR",
                "HTTP_FORWARDED",
                "HTTP_VIA",
                "REMOTE_ADDR"
        };

        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                return ip.split(",")[0].trim();
            }
        }

        return request.getRemoteAddr();
    }
}
