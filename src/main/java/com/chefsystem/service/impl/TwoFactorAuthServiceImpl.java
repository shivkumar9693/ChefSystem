package com.chefsystem.service.impl;

import com.chefsystem.dto.TwoFactorSetupDTO;
import com.chefsystem.entity.TwoFactorSecret;
import com.chefsystem.admin.entity.User;
import com.chefsystem.repository.TwoFactorSecretRepository;
import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.service.TwoFactorAuthService;
import com.chefsystem.util.QRCodeUtil;
import com.chefsystem.util.TotpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TwoFactorAuthServiceImpl implements TwoFactorAuthService {

    private final TwoFactorSecretRepository twoFactorSecretRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public TwoFactorSetupDTO generateSetup(User user) {
        // Generate secret
        String secret = TotpUtil.generateSecret();

        // Generate backup codes
        String[] backupCodes = TotpUtil.generateBackupCodes(10);

        // Save or update secret (not enabled yet)
        TwoFactorSecret twoFactorSecret = twoFactorSecretRepository
                .findByUser(user)
                .orElse(new TwoFactorSecret());

        twoFactorSecret.setUser(user);
        twoFactorSecret.setSecret(secret);
        twoFactorSecret.setIsEnabled(false);

        // Hash backup codes before storing
        String hashedBackupCodes = Arrays.stream(backupCodes)
                .map(passwordEncoder::encode)
                .collect(Collectors.joining(","));
        twoFactorSecret.setBackupCodes(hashedBackupCodes);

        twoFactorSecretRepository.save(twoFactorSecret);

        // Generate QR code
        String qrCodeUrl = QRCodeUtil.generateTotpQRCode(
                secret,
                user.getEmail(),
                "ChefSystem");

        // Return setup DTO
        TwoFactorSetupDTO setupDTO = new TwoFactorSetupDTO();
        setupDTO.setSecret(secret);
        setupDTO.setQrCodeUrl(qrCodeUrl);
        setupDTO.setBackupCodes(backupCodes);
        setupDTO.setAccountName(user.getEmail());

        return setupDTO;
    }

    @Override
    @Transactional
    public void enable2FA(User user, String verificationCode) {
        TwoFactorSecret twoFactorSecret = twoFactorSecretRepository
                .findByUser(user)
                .orElseThrow(() -> new RuntimeException("2FA not set up"));

        // Verify the code
        if (!TotpUtil.verifyCode(twoFactorSecret.getSecret(), verificationCode)) {
            throw new RuntimeException("Invalid verification code");
        }

        // Enable 2FA
        twoFactorSecret.setIsEnabled(true);
        twoFactorSecretRepository.save(twoFactorSecret);

        // Update user
        user.setTwoFactorEnabled(true);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void disable2FA(User user, String password) {
        // Verify password
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Invalid password");
        }

        // Disable 2FA
        twoFactorSecretRepository.findByUser(user).ifPresent(secret -> {
            secret.setIsEnabled(false);
            twoFactorSecretRepository.save(secret);
        });

        // Update user
        user.setTwoFactorEnabled(false);
        userRepository.save(user);
    }

    @Override
    public boolean verifyCode(User user, String code) {
        return twoFactorSecretRepository
                .findByUser(user)
                .filter(TwoFactorSecret::getIsEnabled)
                .map(secret -> TotpUtil.verifyCode(secret.getSecret(), code))
                .orElse(false);
    }

    @Override
    @Transactional
    public boolean verifyBackupCode(User user, String backupCode) {
        TwoFactorSecret twoFactorSecret = twoFactorSecretRepository
                .findByUser(user)
                .filter(TwoFactorSecret::getIsEnabled)
                .orElse(null);

        if (twoFactorSecret == null || twoFactorSecret.getBackupCodes() == null) {
            return false;
        }

        // Check if backup code matches any stored code
        String[] hashedCodes = twoFactorSecret.getBackupCodes().split(",");
        for (int i = 0; i < hashedCodes.length; i++) {
            if (passwordEncoder.matches(backupCode, hashedCodes[i])) {
                // Remove used backup code
                String[] remainingCodes = new String[hashedCodes.length - 1];
                int index = 0;
                for (int j = 0; j < hashedCodes.length; j++) {
                    if (j != i) {
                        remainingCodes[index++] = hashedCodes[j];
                    }
                }
                twoFactorSecret.setBackupCodes(String.join(",", remainingCodes));
                twoFactorSecretRepository.save(twoFactorSecret);
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean is2FAEnabled(User user) {
        return twoFactorSecretRepository.existsByUserAndIsEnabledTrue(user);
    }

    @Override
    @Transactional
    public String[] regenerateBackupCodes(User user) {
        TwoFactorSecret twoFactorSecret = twoFactorSecretRepository
                .findByUser(user)
                .orElseThrow(() -> new RuntimeException("2FA not set up"));

        // Generate new backup codes
        String[] backupCodes = TotpUtil.generateBackupCodes(10);

        // Hash and save
        String hashedBackupCodes = Arrays.stream(backupCodes)
                .map(passwordEncoder::encode)
                .collect(Collectors.joining(","));
        twoFactorSecret.setBackupCodes(hashedBackupCodes);

        twoFactorSecretRepository.save(twoFactorSecret);

        return backupCodes;
    }
}
