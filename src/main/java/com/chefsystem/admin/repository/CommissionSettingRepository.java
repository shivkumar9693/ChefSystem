package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.CommissionSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface CommissionSettingRepository extends JpaRepository<CommissionSetting, Long> {

    @Query("SELECT c FROM CommissionSetting c WHERE c.isActive = true ORDER BY c.effectiveFrom DESC")
    Optional<CommissionSetting> findActiveCommission();

    Optional<CommissionSetting> findTopByOrderByEffectiveFromDesc();
}
