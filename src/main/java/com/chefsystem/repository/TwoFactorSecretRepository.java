package com.chefsystem.repository;

import com.chefsystem.entity.TwoFactorSecret;
import com.chefsystem.admin.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TwoFactorSecretRepository extends JpaRepository<TwoFactorSecret, Long> {

    Optional<TwoFactorSecret> findByUser(User user);

    Optional<TwoFactorSecret> findByUserId(Long userId);

    boolean existsByUserAndIsEnabledTrue(User user);
}
