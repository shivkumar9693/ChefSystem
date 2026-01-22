package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.PlatformSettings;
import com.chefsystem.admin.entity.PlatformSettingsVersion;
import com.chefsystem.admin.entity.SystemAuditLog;
import com.chefsystem.admin.repository.PlatformSettingsRepository;
import com.chefsystem.admin.repository.PlatformSettingsVersionRepository;
import com.chefsystem.admin.repository.SystemAuditLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlatformSettingsService {

    private final PlatformSettingsRepository settingsRepository;
    private final PlatformSettingsVersionRepository versionRepository;
    private final SystemAuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public PlatformSettings getSettings() {
        return settingsRepository.findLatestSettings()
                .orElseGet(() -> {
                    PlatformSettings defaultSettings = new PlatformSettings();
                    return settingsRepository.save(defaultSettings);
                });
    }

    @Transactional
    public PlatformSettings updateSettings(PlatformSettings newSettings, String adminUsername, String ipAddress) {
        return updateSettings(newSettings, adminUsername, ipAddress, true);
    }

    @Transactional
    public PlatformSettings updateSettings(PlatformSettings newSettings, String adminUsername, String ipAddress,
            boolean shouldCreateVersion) {
        PlatformSettings current = getSettings();
        String oldValue = serialize(current);

        validateSettings(newSettings);

        current.setServiceRadiusKm(newSettings.getServiceRadiusKm());
        current.setMaxBookingHours(newSettings.getMaxBookingHours());
        current.setCancellationWindowHours(newSettings.getCancellationWindowHours());
        current.setTaxRate(newSettings.getTaxRate());
        current.setTaxType(newSettings.getTaxType());
        current.setDefaultCurrency(newSettings.getDefaultCurrency());
        current.setSupportedCurrencies(newSettings.getSupportedCurrencies());
        current.setMaintenanceModeActive(newSettings.getMaintenanceModeActive());
        current.setMaintenanceMessage(newSettings.getMaintenanceMessage());
        current.setUpdatedBy(adminUsername);

        PlatformSettings saved = settingsRepository.save(current);
        String newValue = serialize(saved);

        if (shouldCreateVersion) {
            createVersion(saved, adminUsername, "Admin updated platform configuration");
        }

        logAudit("UPDATE_SETTINGS", "PlatformSettings", saved.getId(), oldValue, newValue, adminUsername, ipAddress);

        return saved;
    }

    private void validateSettings(PlatformSettings settings) {
        if (settings.getServiceRadiusKm() < 0)
            throw new IllegalArgumentException("Service radius cannot be negative");
        if (settings.getMaxBookingHours() <= 0)
            throw new IllegalArgumentException("Max booking hours must be positive");
        if (settings.getTaxRate() < 0)
            throw new IllegalArgumentException("Tax rate cannot be negative");
    }

    private void createVersion(PlatformSettings settings, String admin, String summary) {
        List<PlatformSettingsVersion> versions = versionRepository
                .findBySettingsIdOrderByVersionNumberDesc(settings.getId());
        int nextVersion = versions.isEmpty() ? 1 : versions.get(0).getVersionNumber() + 1;

        PlatformSettingsVersion version = new PlatformSettingsVersion();
        version.setSettings(settings);
        version.setVersionNumber(nextVersion);
        version.setConfigData(serialize(settings));
        version.setChangedBy(admin);
        version.setChangeSummary(summary);
        versionRepository.save(version);
    }

    private void logAudit(String action, String entity, Long id, String oldVal, String newVal, String admin,
            String ip) {
        SystemAuditLog log = new SystemAuditLog();
        log.setAction(action);
        log.setEntityName(entity);
        log.setEntityId(id);
        log.setOldValue(oldVal);
        log.setNewValue(newVal);
        log.setPerformedBy(admin);
        log.setIpAddress(ip);
        auditLogRepository.save(log);
    }

    private String serialize(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }

    public List<PlatformSettingsVersion> getVersionHistory() {
        return versionRepository.findBySettingsIdOrderByVersionNumberDesc(getSettings().getId());
    }

    public List<SystemAuditLog> getAuditLogs() {
        return auditLogRepository.findAllByOrderByTimestampDesc();
    }
}
