package com.chefsystem.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
    name = "auth_audit_log",
    indexes = {
        @Index(name = "ix_auth_audit_admin_at", columnList = "admin_user_id,created_at"),
        @Index(name = "ix_auth_audit_created_at", columnList = "created_at"),
        @Index(name = "ix_auth_audit_event_type", columnList = "event_type")
    }
)
public class AuthAuditLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne
  @JoinColumn(name = "admin_user_id")
  private AdminUser adminUser;

  @Column(name = "email", length = 190)
  private String email;

  @Enumerated(EnumType.STRING)
  @Column(name = "event_type", nullable = false, length = 50)
  private AuthEventType eventType;

  @Column(name = "ip_address", length = 64)
  private String ipAddress;

  @Column(name = "user_agent", length = 600)
  private String userAgent;

  @Column(name = "session_id", length = 120)
  private String sessionId;

  @Column(name = "details", length = 1000)
  private String details;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();
}

