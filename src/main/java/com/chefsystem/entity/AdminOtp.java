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
    name = "admin_otp",
    indexes = {
        @Index(name = "ix_admin_otp_admin_purpose_expires", columnList = "admin_user_id,purpose,expires_at"),
        @Index(name = "ix_admin_otp_expires_at", columnList = "expires_at")
    }
)
public class AdminOtp {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "admin_user_id", nullable = false)
  private AdminUser adminUser;

  @Enumerated(EnumType.STRING)
  @Column(name = "purpose", nullable = false, length = 30)
  private OtpPurpose purpose;

  /**
   * Store a BCrypt hash of the OTP (no plain OTP at rest).
   */
  @Column(name = "otp_hash", nullable = false, length = 120)
  private String otpHash;

  @Column(name = "issued_at", nullable = false)
  private Instant issuedAt = Instant.now();

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "consumed_at")
  private Instant consumedAt;

  @Column(name = "attempts", nullable = false)
  private int attempts = 0;

  public boolean isExpired() {
    return expiresAt != null && expiresAt.isBefore(Instant.now());
  }

  public boolean isConsumed() {
    return consumedAt != null;
  }
}

