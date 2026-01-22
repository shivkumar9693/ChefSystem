package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.PlatformSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface PlatformSettingsRepository extends JpaRepository<PlatformSettings, Long> {
    @Query("SELECT s FROM PlatformSettings s ORDER BY s.id DESC LIMIT 1")
    Optional<PlatformSettings> findLatestSettings();
}
