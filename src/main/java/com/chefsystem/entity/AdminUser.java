package com.chefsystem.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
    name = "admin_user",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_admin_user_email", columnNames = {"email"})
    },
    indexes = {
        @Index(name = "ix_admin_user_email", columnList = "email"),
        @Index(name = "ix_admin_user_locked_until", columnList = "locked_until")
    }
)
public class AdminUser {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "email", nullable = false, length = 190)
  private String email;

  /**
   * BCrypt hash (FR-ADM-AUTH-03).
   */
  @Column(name = "password_hash", nullable = false, length = 120)
  private String passwordHash;

  @Column(name = "enabled", nullable = false)
  private boolean enabled = true;

  /**
   * Optional two-factor authentication (FR-ADM-AUTH-05).
   */
  @Column(name = "two_factor_enabled", nullable = false)
  private boolean twoFactorEnabled = false;

  /**
   * Failed login tracking + lockout (FR-ADM-AUTH-09).
   */
  @Column(name = "failed_login_attempts", nullable = false)
  private int failedLoginAttempts = 0;

  @Column(name = "last_failed_login_at")
  private Instant lastFailedLoginAt;

  @Column(name = "locked_until")
  private Instant lockedUntil;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "admin_user_role", joinColumns = @JoinColumn(name = "admin_user_id"))
  @Enumerated(EnumType.STRING)
  @Column(name = "role", nullable = false, length = 30)
  private Set<AdminRole> roles = new HashSet<>();

  public boolean isLockedNow() {
    return lockedUntil != null && lockedUntil.isAfter(Instant.now());
  }
}

