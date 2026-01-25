package com.chefsystem.service;

import com.chefsystem.entity.ChefAccount;

public interface ChefSecurityService {
    // 9.1.1 2FA
    boolean isTwoFactorEnabled(String email);

    String generateTwoFactorSecret(String email);

    boolean verifyTwoFactorCode(String email, String code);

    void enableTwoFactor(String email, boolean enable);

    // 9.1.2 Password Reset
    void requestPasswordReset(String email);

    void resetPassword(String token, String newPassword);

    void changePassword(String email, String currentPassword, String newPassword);

    void requestPasswordChangeOtp(String email);

    void verifyOtpAndChangePassword(String email, String otp, String newPassword);

    // 9.2.1 GDPR
    void updateGdprConsent(String email, boolean consent);

    // 9.2.2 Data Access & Deletion
    void requestDataDeletion(String email);

    // 9.2.3 Document Encryption (Simulation)
    String encryptDocumentUrl(String url);

    String decryptDocumentUrl(String encryptedUrl);
}
