package com.chefsystem.service;

import com.chefsystem.entity.AuditLog;
import com.chefsystem.admin.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service for audit logging of security events (FR-11.2.4)
 */
public interface AuditLogService {

        /**
         * Log authentication event
         */
        void logAuthentication(User user, String eventType, AuditLog.EventStatus status,
                        String description, HttpServletRequest request);

        /**
         * Log authorization event
         */
        void logAuthorization(User user, String eventType, AuditLog.EventStatus status,
                        String description, HttpServletRequest request);

        /**
         * Log data access event
         */
        void logDataAccess(User user, String eventType, AuditLog.EventStatus status,
                        String description, HttpServletRequest request);

        /**
         * Log data modification event
         */
        void logDataModification(User user, String eventType, AuditLog.EventStatus status,
                        String description, HttpServletRequest request);

        /**
         * Log payment event
         */
        void logPayment(User user, String eventType, AuditLog.EventStatus status,
                        String description, HttpServletRequest request);

        /**
         * Log security event
         */
        void logSecurity(User user, String eventType, AuditLog.EventStatus status,
                        String description, HttpServletRequest request);

        /**
         * Log compliance event
         */
        void logCompliance(User user, String eventType, AuditLog.EventStatus status,
                        String description, HttpServletRequest request);

        /**
         * Get audit logs for a user
         */
        Page<AuditLog> getUserAuditLogs(User user, Pageable pageable);

        /**
         * Get audit logs by category
         */
        Page<AuditLog> getAuditLogsByCategory(AuditLog.EventCategory category, Pageable pageable);
}
