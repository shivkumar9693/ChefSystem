package com.chefsystem.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TwoFactorSetupDTO {
    private String secret;
    private String qrCodeUrl;
    private String[] backupCodes;
    private String issuer = "ChefSystem";
    private String accountName;
}
