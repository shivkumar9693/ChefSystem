package com.chefsystem.controller;

import com.chefsystem.entity.Notification;
import com.chefsystem.service.NotificationService;
import com.chefsystem.security.CustomerUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class CustomerNotificationController {

    private final NotificationService notificationService;

    @GetMapping("/customer/notifications")
    public String viewNotifications(@AuthenticationPrincipal CustomerUserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/auth/login";
        }
        String email = userDetails.getCustomer().getEmail();

        List<Notification> notifications = notificationService.getNotifications(email);
        long unreadCount = notificationService.getUnreadCount(email);

        model.addAttribute("notifications", notifications);
        model.addAttribute("unreadCount", unreadCount);
        model.addAttribute("activePage", "notifications");
        model.addAttribute("user", userDetails.getCustomer());

        return "customer/notifications";
    }

    @PostMapping("/customer/notifications/{id}/read")
    public String markAsRead(@PathVariable Long id) {
        notificationService.markAsRead(id);
        return "redirect:/customer/notifications";
    }

    @PostMapping("/customer/notifications/read-all")
    public String markAllAsRead(@AuthenticationPrincipal CustomerUserDetails userDetails) {
        if (userDetails != null) {
            notificationService.markAllAsRead(userDetails.getCustomer().getEmail());
        }
        return "redirect:/customer/notifications";
    }

    @PostMapping("/customer/notifications/{id}/delete")
    public String deleteNotification(@PathVariable Long id) {
        notificationService.deleteNotification(id);
        return "redirect:/customer/notifications";
    }
}
