package com.chefsystem.admin.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "admin_audit_logs")
@Data
public class AdminAuditLog extends BaseEntity {

    @Column(nullable = false)
    private String adminEmail;

    @Column(nullable = false)
    private String action; // APPROVE_CHEF, REJECT_CHEF, SUSPEND_CHEF, etc.

    @Column(nullable = false)
    private String targetType; // CHEF, USER, BOOKING, etc.

    private Long targetId;

    @Column(columnDefinition = "TEXT")
    private String details; // JSON or description

    @Column(columnDefinition = "TEXT")
    private String reason; // Reason for action

    private String ipAddress;

    @Column(nullable = false)
    private LocalDateTime timestamp = LocalDateTime.now();
}
