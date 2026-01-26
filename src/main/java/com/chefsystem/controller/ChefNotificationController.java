package com.chefsystem.controller;

import com.chefsystem.entity.NotificationPreference;
import com.chefsystem.service.ChefDashboardService;
import com.chefsystem.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/chef/notifications")
@RequiredArgsConstructor
public class ChefNotificationController {

    private final NotificationService notificationService;
    private final ChefDashboardService dashboardService;

    @GetMapping
    public String viewNotifications(Model model, @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String test) {
        String email = userDetails.getUsername();

        if ("true".equals(test)) {
            notificationService.sendNotification(email,
                    com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                    "Test Notification",
                    "This is a test notification generated at " + java.time.LocalDateTime.now(),
                    "/chef/notifications");
        }

        model.addAttribute("chef", dashboardService.getChefProfile(email));
        model.addAttribute("notifications", notificationService.getNotifications(email));
        model.addAttribute("unreadCount", notificationService.getUnreadCount(email));
        model.addAttribute("preferences", notificationService.getPreferences(email));
        return "chef/notifications";
    }

    @PostMapping("/mark-all-read")
    public String markAllRead(@AuthenticationPrincipal UserDetails userDetails) {
        notificationService.markAllAsRead(userDetails.getUsername());
        return "redirect:/chef/notifications";
    }

    @PostMapping("/{id}/read")
    @ResponseBody
    public String markAsRead(@PathVariable Long id) {
        notificationService.markAsRead(id);
        return "success";
    }

    @PostMapping("/preferences")
    public String updatePreferences(@ModelAttribute NotificationPreference preferences,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        notificationService.updatePreferences(userDetails.getUsername(), preferences);
        redirectAttributes.addFlashAttribute("success", "Preferences updated successfully.");
        return "redirect:/chef/notifications";
    }

    @PostMapping("/{id}/delete")
    public String deleteNotification(@PathVariable Long id) {
        notificationService.deleteNotification(id);
        return "redirect:/chef/notifications";
    }
}
