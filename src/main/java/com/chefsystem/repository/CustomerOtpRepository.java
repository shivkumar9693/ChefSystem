package com.chefsystem.repository;

import com.chefsystem.entity.CustomerOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CustomerOtpRepository extends JpaRepository<CustomerOtp, Long> {
    Optional<CustomerOtp> findByEmail(String email);

    void deleteByEmail(String email);
}
