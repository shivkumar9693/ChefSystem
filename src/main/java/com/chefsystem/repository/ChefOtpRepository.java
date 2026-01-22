package com.chefsystem.repository;

import com.chefsystem.entity.ChefOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ChefOtpRepository extends JpaRepository<ChefOtp, Long> {
    Optional<ChefOtp> findByContactTargetAndOtpCode(String contactTarget, String otpCode);

    void deleteByContactTarget(String contactTarget);
}
