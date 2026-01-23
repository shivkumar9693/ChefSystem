-- NOTIFICATIONS SCHEMA

-- 1. Notification
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    chef_account_id BIGINT NOT NULL,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    action_url VARCHAR(255),
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_chef FOREIGN KEY (chef_account_id) REFERENCES chef_accounts(id)
);

-- 2. Notification Preferences
CREATE TABLE notification_preferences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    chef_account_id BIGINT NOT NULL UNIQUE,
    email_enabled BOOLEAN DEFAULT TRUE,
    in_app_enabled BOOLEAN DEFAULT TRUE,
    notify_booking_request BOOLEAN DEFAULT TRUE,
    notify_booking_status BOOLEAN DEFAULT TRUE,
    notify_payment BOOLEAN DEFAULT TRUE,
    notify_verification BOOLEAN DEFAULT TRUE,
    notify_reminders BOOLEAN DEFAULT TRUE,
    CONSTRAINT fk_pref_chef FOREIGN KEY (chef_account_id) REFERENCES chef_accounts(id)
);

CREATE INDEX idx_notification_chef_read ON notifications(chef_account_id, is_read);
