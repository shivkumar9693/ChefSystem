package com.chefsystem.util;

import org.apache.commons.codec.binary.Base32;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Utility class for Time-based One-Time Password (TOTP) generation and
 * validation
 * Implements RFC 6238 standard
 */
public class TotpUtil {

    private static final int SECRET_SIZE = 20; // 160 bits
    private static final int CODE_DIGITS = 6;
    private static final int TIME_STEP = 30; // seconds
    private static final int WINDOW = 1; // Allow 1 time step before/after for clock skew

    /**
     * Generate a random secret key for TOTP
     */
    public static String generateSecret() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[SECRET_SIZE];
        random.nextBytes(bytes);
        Base32 base32 = new Base32();
        return base32.encodeToString(bytes);
    }

    /**
     * Generate TOTP code for current time
     */
    public static String generateCode(String secret) {
        long timeIndex = System.currentTimeMillis() / 1000 / TIME_STEP;
        return generateCode(secret, timeIndex);
    }

    /**
     * Generate TOTP code for specific time index
     */
    private static String generateCode(String secret, long timeIndex) {
        try {
            Base32 base32 = new Base32();
            byte[] key = base32.decode(secret);
            byte[] data = new byte[8];
            long value = timeIndex;
            for (int i = 8; i-- > 0; value >>>= 8) {
                data[i] = (byte) value;
            }

            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);

            int offset = hash[hash.length - 1] & 0xF;
            long truncatedHash = 0;
            for (int i = 0; i < 4; ++i) {
                truncatedHash <<= 8;
                truncatedHash |= (hash[offset + i] & 0xFF);
            }

            truncatedHash &= 0x7FFFFFFF;
            truncatedHash %= (long) Math.pow(10, CODE_DIGITS);

            return String.format("%0" + CODE_DIGITS + "d", truncatedHash);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("Error generating TOTP code", e);
        }
    }

    /**
     * Verify TOTP code with time window for clock skew
     */
    public static boolean verifyCode(String secret, String code) {
        long timeIndex = System.currentTimeMillis() / 1000 / TIME_STEP;

        // Check current time window
        if (generateCode(secret, timeIndex).equals(code)) {
            return true;
        }

        // Check previous and next windows for clock skew
        for (int i = -WINDOW; i <= WINDOW; i++) {
            if (i == 0)
                continue; // Already checked
            if (generateCode(secret, timeIndex + i).equals(code)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Generate backup codes for account recovery
     */
    public static String[] generateBackupCodes(int count) {
        SecureRandom random = new SecureRandom();
        String[] codes = new String[count];

        for (int i = 0; i < count; i++) {
            // Generate 8-character alphanumeric code
            StringBuilder code = new StringBuilder();
            String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
            for (int j = 0; j < 8; j++) {
                code.append(chars.charAt(random.nextInt(chars.length())));
            }
            codes[i] = code.toString();
        }

        return codes;
    }

    /**
     * Generate TOTP URI for QR code generation
     */
    public static String generateTotpUri(String secret, String accountName, String issuer) {
        try {
            String encodedIssuer = java.net.URLEncoder.encode(issuer, "UTF-8").replace("+", "%20");
            String encodedAccount = java.net.URLEncoder.encode(accountName, "UTF-8").replace("+", "%20");
            return String.format(
                    "otpauth://totp/%s:%s?secret=%s&issuer=%s&algorithm=SHA1&digits=%d&period=%d",
                    encodedIssuer,
                    encodedAccount,
                    secret,
                    encodedIssuer,
                    CODE_DIGITS,
                    TIME_STEP);
        } catch (java.io.UnsupportedEncodingException e) {
            throw new RuntimeException("Error encoding TOTP URI", e);
        }
    }
}
