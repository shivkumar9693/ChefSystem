-- EARNINGS & PAYOUTS MODULE SCHEMA

-- 1. Chef Payout Settings (Bank/Wallet)
CREATE TABLE chef_payout_settings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    chef_account_id BIGINT NOT NULL,
    bank_account_number VARCHAR(255),
    ifsc_code VARCHAR(50),
    bank_name VARCHAR(100),
    account_holder_name VARCHAR(100),
    upi_id VARCHAR(100),
    preferred_method VARCHAR(255) DEFAULT 'BANK_TRANSFER',
    is_verified BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_chef_payout_account FOREIGN KEY (chef_account_id) REFERENCES chef_accounts(id)
);

-- 2. Chef Transactions (Ledger)
CREATE TABLE chef_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    chef_account_id BIGINT NOT NULL,
    booking_id BIGINT,
    type VARCHAR(50) NOT NULL, -- CREDIT, DEBIT
    amount DECIMAL(10, 2) NOT NULL,
    description VARCHAR(255) NOT NULL,
    status VARCHAR(50) DEFAULT 'PENDING',
    transaction_reference VARCHAR(100), -- External ID
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_transaction_chef FOREIGN KEY (chef_account_id) REFERENCES chef_accounts(id),
    CONSTRAINT fk_transaction_booking FOREIGN KEY (booking_id) REFERENCES bookings(id)
);

-- Indexes for performance
CREATE INDEX idx_transaction_chef ON chef_transactions(chef_account_id);
CREATE INDEX idx_transaction_created_at ON chef_transactions(created_at);
