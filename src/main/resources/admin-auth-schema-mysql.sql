-- ADMIN AUTHENTICATION & SECURITY MODULE – Database schema (MySQL)

-- Admin users + lockout tracking + optional 2FA flag
CREATE TABLE IF NOT EXISTS admin_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(190) NOT NULL,
  password_hash VARCHAR(120) NOT NULL,
  enabled BIT(1) NOT NULL DEFAULT 1,
  two_factor_enabled BIT(1) NOT NULL DEFAULT 0,
  failed_login_attempts INT NOT NULL DEFAULT 0,
  last_failed_login_at DATETIME(6) NULL,
  locked_until DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uk_admin_user_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE INDEX ix_admin_user_email ON admin_user(email);
CREATE INDEX ix_admin_user_locked_until ON admin_user(locked_until);

-- RBAC roles
CREATE TABLE IF NOT EXISTS admin_user_role (
  admin_user_id BIGINT NOT NULL,
  role VARCHAR(30) NOT NULL,
  PRIMARY KEY (admin_user_id, role),
  CONSTRAINT fk_admin_user_role_user FOREIGN KEY (admin_user_id) REFERENCES admin_user(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- OTP records
CREATE TABLE IF NOT EXISTS admin_otp (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  admin_user_id BIGINT NOT NULL,
  purpose VARCHAR(30) NOT NULL,
  otp_hash VARCHAR(120) NOT NULL,
  issued_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  expires_at DATETIME(6) NOT NULL,
  consumed_at DATETIME(6) NULL,
  attempts INT NOT NULL DEFAULT 0,
  CONSTRAINT fk_admin_otp_user FOREIGN KEY (admin_user_id) REFERENCES admin_user(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX ix_admin_otp_admin_purpose_expires ON admin_otp(admin_user_id, purpose, expires_at);

-- Authentication audit trail
CREATE TABLE IF NOT EXISTS auth_audit_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  admin_user_id BIGINT NULL,
  email VARCHAR(190) NULL,
  event_type VARCHAR(50) NOT NULL,
  ip_address VARCHAR(64) NULL,
  user_agent VARCHAR(600) NULL,
  session_id VARCHAR(120) NULL,
  details VARCHAR(1000) NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_auth_audit_user FOREIGN KEY (admin_user_id) REFERENCES admin_user(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE INDEX ix_auth_audit_created_at ON auth_audit_log(created_at);

-- Device logging
CREATE TABLE IF NOT EXISTS admin_login_device (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  admin_user_id BIGINT NOT NULL,
  device_hash VARCHAR(64) NOT NULL,
  ip_address VARCHAR(64) NULL,
  user_agent VARCHAR(600) NULL,
  first_seen_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  last_seen_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_admin_device_user FOREIGN KEY (admin_user_id) REFERENCES admin_user(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX ix_admin_device_device_hash ON admin_login_device(device_hash);

-- Session record table
CREATE TABLE IF NOT EXISTS admin_session (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  admin_user_id BIGINT NOT NULL,
  session_id VARCHAR(120) NOT NULL,
  ip_address VARCHAR(64) NULL,
  user_agent VARCHAR(600) NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  last_seen_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  ended_at DATETIME(6) NULL,
  active BIT(1) NOT NULL DEFAULT 1,
  CONSTRAINT fk_admin_session_user FOREIGN KEY (admin_user_id) REFERENCES admin_user(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX ix_admin_session_session_id ON admin_session(session_id);