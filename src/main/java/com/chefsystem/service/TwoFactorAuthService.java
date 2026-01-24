package com.chefsystem.service;

import com.chefsystem.dto.TwoFactorSetupDTO;
import com.chefsystem.admin.entity.User;

/**
 * Service for managing two-factor authentication
 */
public interface TwoFactorAuthService {

    /**
     * Generate 2FA setup data (secret, QR code, backup codes)
     */
    TwoFactorSetupDTO generateSetup(User user);

    /**
     * Enable 2FA for user after verification
     */
    void enable2FA(User user, String verificationCode);

    /**
     * Disable 2FA for user
     */
    void disable2FA(User user, String password);

    /**
     * Verify 2FA code during login
     */
    boolean verifyCode(User user, String code);

    /**
     * Verify backup code
     */
    boolean verifyBackupCode(User user, String backupCode);

    /**
     * Check if user has 2FA enabled
     */
    boolean is2FAEnabled(User user);

    /**
     * Regenerate backup codes
     */
    String[] regenerateBackupCodes(User user);
}
