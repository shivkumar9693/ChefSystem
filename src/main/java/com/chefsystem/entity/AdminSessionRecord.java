package com.chefsystem.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
    name = "admin_session",
    indexes = {
        @Index(name = "ix_admin_session_admin_active", columnList = "admin_user_id,active"),
        @Index(name = "ix_admin_session_session_id", columnList = "session_id")
    }
)
public class AdminSessionRecord {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "admin_user_id", nullable = false)
  private AdminUser adminUser;

  @Column(name = "session_id", nullable = false, length = 120)
  private String sessionId;

  @Column(name = "ip_address", length = 64)
  private String ipAddress;

  @Column(name = "user_agent", length = 600)
  private String userAgent;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "last_seen_at", nullable = false)
  private Instant lastSeenAt = Instant.now();

  @Column(name = "ended_at")
  private Instant endedAt;

  @Column(name = "active", nullable = false)
  private boolean active = true;
}

