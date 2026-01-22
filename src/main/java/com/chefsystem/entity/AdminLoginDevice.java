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
    name = "admin_login_device",
    indexes = {
        @Index(name = "ix_admin_device_admin_last_seen", columnList = "admin_user_id,last_seen_at"),
        @Index(name = "ix_admin_device_device_hash", columnList = "device_hash")
    }
)
public class AdminLoginDevice {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "admin_user_id", nullable = false)
  private AdminUser adminUser;

  /**
   * Deterministic fingerprint hash: sha256(lower(email) + '|' + userAgent).
   */
  @Column(name = "device_hash", nullable = false, length = 64)
  private String deviceHash;

  @Column(name = "ip_address", length = 64)
  private String ipAddress;

  @Column(name = "user_agent", length = 600)
  private String userAgent;

  @Column(name = "first_seen_at", nullable = false)
  private Instant firstSeenAt = Instant.now();

  @Column(name = "last_seen_at", nullable = false)
  private Instant lastSeenAt = Instant.now();
}

