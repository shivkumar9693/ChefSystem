package com.chefsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "customer_otps")
@Data
public class CustomerOtp {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;
    private String otpCode;
    private java.time.LocalDateTime expiryTime;

    public java.time.LocalDateTime getExpiryTime() {
        return expiryTime;
    }

    public void setExpiryTime(java.time.LocalDateTime expiryTime) {
        this.expiryTime = expiryTime;
    }
}
