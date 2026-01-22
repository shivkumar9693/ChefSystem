package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.PlatformSettingsVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PlatformSettingsVersionRepository extends JpaRepository<PlatformSettingsVersion, Long> {
    List<PlatformSettingsVersion> findBySettingsIdOrderByVersionNumberDesc(Long settingsId);
}
