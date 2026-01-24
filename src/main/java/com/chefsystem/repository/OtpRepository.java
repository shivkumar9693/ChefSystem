package com.chefsystem.repository;

import com.chefsystem.entity.Otp;
import com.chefsystem.admin.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface OtpRepository extends JpaRepository<Otp, Long> {

        Optional<Otp> findByUserAndOtpCodeAndPurposeAndIsUsedFalse(
                        User user,
                        String otpCode,
                        Otp.OtpPurpose purpose);

        Optional<Otp> findByOtpCodeAndPurposeAndIsUsedFalseAndExpiresAtAfter(
                        String otpCode,
                        Otp.OtpPurpose purpose,
                        LocalDateTime currentTime);

        @Modifying
        @Query("UPDATE Otp o SET o.isUsed = true WHERE o.user = :user AND o.purpose = :purpose AND o.isUsed = false")
        void invalidateAllUserOtps(User user, Otp.OtpPurpose purpose);

        @Modifying
        @Query("DELETE FROM Otp o WHERE o.expiresAt < :expiryTime")
        void deleteExpiredOtps(LocalDateTime expiryTime);
}
