package com.chefsystem.repository;

import com.chefsystem.entity.ChefPayoutSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ChefPayoutSettingsRepository extends JpaRepository<ChefPayoutSettings, Long> {
    Optional<ChefPayoutSettings> findByChef_Id(Long chefId);
}
