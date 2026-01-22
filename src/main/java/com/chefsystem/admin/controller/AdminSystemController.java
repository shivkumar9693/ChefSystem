package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.PlatformSettings;
import com.chefsystem.admin.service.PlatformSettingsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/admin/system/settings")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminSystemController {

    private final PlatformSettingsService settingsService;

    @GetMapping
    public String viewSettings(Model model) {
        model.addAttribute("settings", settingsService.getSettings());
        model.addAttribute("versions", settingsService.getVersionHistory());
        model.addAttribute("auditLogs", settingsService.getAuditLogs());
        model.addAttribute("pageTitle", "Platform Configuration");
        return "admin/system/settings";
    }

    @PostMapping("/update")
    public String updateSettings(@ModelAttribute PlatformSettings settings,
            Principal principal,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            settingsService.updateSettings(settings, principal.getName(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "Platform settings updated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to update settings: " + e.getMessage());
        }
        return "redirect:/admin/system/settings";
    }

    @PostMapping("/maintenance/toggle")
    public String toggleMaintenance(Principal principal,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        PlatformSettings settings = settingsService.getSettings();
        settings.setMaintenanceModeActive(!settings.getMaintenanceModeActive());
        settingsService.updateSettings(settings, principal.getName(), request.getRemoteAddr(), false);

        String status = settings.getMaintenanceModeActive() ? "Enabled" : "Disabled";
        redirectAttributes.addFlashAttribute("success", "Maintenance Mode has been " + status);
        return "redirect:/admin/system/settings";
    }
}
