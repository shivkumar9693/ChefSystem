package com.chefsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "chef_otps")
@Data
public class ChefOtp {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String contactTarget; // Email or Phone
    private String otpCode;
    private LocalDateTime expiryTime;
    private Integer retryCount = 0;
}
