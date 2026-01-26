package com.chefsystem.service.impl;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefOtp;
import com.chefsystem.entity.NotificationType;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.ChefOtpRepository;
import com.chefsystem.service.ChefSecurityService;
import com.chefsystem.service.NotificationService;
import com.chefsystem.service.MailService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChefSecurityServiceImpl implements ChefSecurityService {

    private final ChefAccountRepository chefAccountRepository;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;
    private final ChefOtpRepository otpRepository;
    private final MailService mailService;
    private final com.chefsystem.admin.repository.UserRepository adminUserRepository;
    private final com.chefsystem.service.ComplianceService complianceService;

    @Override
    public boolean isTwoFactorEnabled(String email) {
        return chefAccountRepository.findByEmail(email)
                .map(ChefAccount::isTwoFactorEnabled)
                .orElse(false);
    }

    @Override
    public String generateTwoFactorSecret(String email) {
        // In DB, would store secret. For MVP, just return a dummy secret for QR code
        // gen
        ChefAccount chef = getChef(email);
        String secret = UUID.randomUUID().toString();
        chef.setTwoFactorSecret(secret); // In prod, encrypt this!
        chefAccountRepository.save(chef);
        return secret;
    }

    @Override
    public boolean verifyTwoFactorCode(String email, String code) {
        // MVP: Accept "123456" or actual TOTP validation logic (requires library)
        return "123456".equals(code);
    }

    @Override
    @Transactional
    public void enableTwoFactor(String email, boolean enable) {
        ChefAccount chef = getChef(email);
        chef.setTwoFactorEnabled(enable);
        chefAccountRepository.save(chef);

        notificationService.sendNotification(email, NotificationType.SYSTEM_ALERT,
                "Security Update", "Two-Factor Authentication has been " + (enable ? "enabled" : "disabled") + ".",
                null);
    }

    @Override
    public void requestPasswordReset(String email) {
        ChefAccount chef = getChef(email);
        String token = UUID.randomUUID().toString();
        chef.setResetToken(token);
        chef.setResetTokenExpiry(LocalDateTime.now().plusMinutes(15));
        chefAccountRepository.save(chef);

        // FR-9.1.2 Send OTP/Link (Here simulating link)
        notificationService.sendNotification(email, NotificationType.SYSTEM_ALERT,
                "Password Reset", "Your reset token is: " + token, null);
    }

    @Override
    public void resetPassword(String token, String newPassword) {
        // Logic to find chef by token (Repo method needed)
        // For MVP assuming email flow or token lookup separately
    }

    @Override
    public void changePassword(String email, String currentPassword, String newPassword) {
        ChefAccount chef = getChef(email);

        if (!passwordEncoder.matches(currentPassword, chef.getPasswordHash())) {
            throw new RuntimeException("Current password is incorrect");
        }

        chef.setPasswordHash(passwordEncoder.encode(newPassword));
        chefAccountRepository.save(chef);

        // Send notification in separate transaction to avoid rollback issues
        sendPasswordChangeNotification(email);
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    private void sendPasswordChangeNotification(String email) {
        try {
            notificationService.sendNotification(email, NotificationType.SYSTEM_ALERT,
                    "Password Changed", "Your password was successfully changed.", null);
        } catch (Exception e) {
            // Notification failed but password was changed successfully - ignore error
        }
    }

    @Override
    public void updateGdprConsent(String email, boolean consent) {
        ChefAccount chef = getChef(email);
        chef.setConsentGdpr(consent);
        chef.setConsentDate(LocalDateTime.now());
        chefAccountRepository.save(chef);
    }

    @Override
    @Transactional
    public void requestDataDeletion(String email) {
        // Fetch Admin User entity
        com.chefsystem.admin.entity.User user = adminUserRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User profile not found for compliance request"));

        // Process via Compliance Service (Creates Request ticket + Locks account)
        complianceService.processAccountDeletion(user);

        // Notify Chef
        notificationService.sendNotification(email, NotificationType.SYSTEM_ALERT,
                "Data Deletion Request",
                "Your request for data deletion has been received and is being processed. Your account is now locked for security.",
                null);
    }

    @Override
    public String encryptDocumentUrl(String url) {
        // Placeholder for FR-9.2.3
        return "enc_" + url;
    }

    @Override
    public String decryptDocumentUrl(String encryptedUrl) {
        if (encryptedUrl.startsWith("enc_"))
            return encryptedUrl.substring(4);
        return encryptedUrl;
    }

    @Override
    @Transactional
    public void requestPasswordChangeOtp(String email) {
        ChefAccount chef = getChef(email);

        // Generate 6-digit OTP
        String otp = String.format("%06d", new Random().nextInt(999999));

        // Save OTP
        ChefOtp chefOtp = new ChefOtp();
        chefOtp.setContactTarget(email);
        chefOtp.setOtpCode(otp);
        chefOtp.setExpiryTime(LocalDateTime.now().plusMinutes(10));

        otpRepository.deleteByContactTarget(email);
        otpRepository.save(chefOtp);

        // Send Email
        String htmlBody = com.chefsystem.util.EmailTemplates.getOtpTemplate(chef.getFullName(), otp, "password change");
        mailService.sendHtml(email, "ChefSystem - Password Change Verification", htmlBody);
    }

    @Override
    @Transactional
    public void verifyOtpAndChangePassword(String email, String otp, String newPassword) {
        ChefOtp chefOtp = otpRepository.findByContactTargetAndOtpCode(email, otp)
                .orElseThrow(() -> new RuntimeException("Invalid verification code"));

        if (chefOtp.getExpiryTime().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Verification code has expired");
        }

        ChefAccount chef = getChef(email);
        chef.setPasswordHash(passwordEncoder.encode(newPassword));
        chefAccountRepository.save(chef);

        otpRepository.delete(chefOtp);

        sendPasswordChangeNotification(email);
    }

    private ChefAccount getChef(String email) {
        return chefAccountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found"));
    }
}
