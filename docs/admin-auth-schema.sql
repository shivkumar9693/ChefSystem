-- ADMIN AUTHENTICATION & SECURITY MODULE – Database schema (PostgreSQL)
-- Derived strictly from FR-ADM-AUTH-01 .. FR-ADM-AUTH-20.

-- Admin users + lockout tracking + optional 2FA flag
CREATE TABLE IF NOT EXISTS admin_user (
  id BIGSERIAL PRIMARY KEY,
  email VARCHAR(190) NOT NULL,
  password_hash VARCHAR(120) NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  two_factor_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  failed_login_attempts INT NOT NULL DEFAULT 0,
  last_failed_login_at TIMESTAMPTZ NULL,
  locked_until TIMESTAMPTZ NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT uk_admin_user_email UNIQUE (email)
);
CREATE INDEX IF NOT EXISTS ix_admin_user_email ON admin_user(email);
CREATE INDEX IF NOT EXISTS ix_admin_user_locked_until ON admin_user(locked_until);

-- RBAC roles (stored as enum strings)
CREATE TABLE IF NOT EXISTS admin_user_role (
  admin_user_id BIGINT NOT NULL REFERENCES admin_user(id) ON DELETE CASCADE,
  role VARCHAR(30) NOT NULL,
  PRIMARY KEY (admin_user_id, role)
);

-- OTP records for password reset + 2FA
CREATE TABLE IF NOT EXISTS admin_otp (
  id BIGSERIAL PRIMARY KEY,
  admin_user_id BIGINT NOT NULL REFERENCES admin_user(id) ON DELETE CASCADE,
  purpose VARCHAR(30) NOT NULL,
  otp_hash VARCHAR(120) NOT NULL,
  issued_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  expires_at TIMESTAMPTZ NOT NULL,
  consumed_at TIMESTAMPTZ NULL,
  attempts INT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS ix_admin_otp_admin_purpose_expires ON admin_otp(admin_user_id, purpose, expires_at);
CREATE INDEX IF NOT EXISTS ix_admin_otp_expires_at ON admin_otp(expires_at);

-- Authentication audit trail (IP/device/session + event type + details)
CREATE TABLE IF NOT EXISTS auth_audit_log (
  id BIGSERIAL PRIMARY KEY,
  admin_user_id BIGINT NULL REFERENCES admin_user(id) ON DELETE SET NULL,
  email VARCHAR(190) NULL,
  event_type VARCHAR(50) NOT NULL,
  ip_address VARCHAR(64) NULL,
  user_agent VARCHAR(600) NULL,
  session_id VARCHAR(120) NULL,
  details VARCHAR(1000) NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS ix_auth_audit_admin_at ON auth_audit_log(admin_user_id, created_at);
CREATE INDEX IF NOT EXISTS ix_auth_audit_created_at ON auth_audit_log(created_at);
CREATE INDEX IF NOT EXISTS ix_auth_audit_event_type ON auth_audit_log(event_type);

-- Device logging
CREATE TABLE IF NOT EXISTS admin_login_device (
  id BIGSERIAL PRIMARY KEY,
  admin_user_id BIGINT NOT NULL REFERENCES admin_user(id) ON DELETE CASCADE,
  device_hash VARCHAR(64) NOT NULL,
  ip_address VARCHAR(64) NULL,
  user_agent VARCHAR(600) NULL,
  first_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  last_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS ix_admin_device_admin_last_seen ON admin_login_device(admin_user_id, last_seen_at);
CREATE INDEX IF NOT EXISTS ix_admin_device_device_hash ON admin_login_device(device_hash);

-- Session record table (tracks admin sessions for auditing/force logout visibility)
CREATE TABLE IF NOT EXISTS admin_session (
  id BIGSERIAL PRIMARY KEY,
  admin_user_id BIGINT NOT NULL REFERENCES admin_user(id) ON DELETE CASCADE,
  session_id VARCHAR(120) NOT NULL,
  ip_address VARCHAR(64) NULL,
  user_agent VARCHAR(600) NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  last_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  ended_at TIMESTAMPTZ NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE INDEX IF NOT EXISTS ix_admin_session_admin_active ON admin_session(admin_user_id, active);
CREATE INDEX IF NOT EXISTS ix_admin_session_session_id ON admin_session(session_id);

