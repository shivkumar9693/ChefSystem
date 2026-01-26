package com.chefsystem.service;

import com.chefsystem.entity.Notification;
import com.chefsystem.entity.NotificationPreference;
import com.chefsystem.entity.NotificationType;

import java.util.List;

public interface NotificationService {
    void sendNotification(String recipientEmail, NotificationType type, String title, String message, String actionUrl);

    List<Notification> getNotifications(String email);

    long getUnreadCount(String email);

    void markAsRead(Long notificationId);

    void markAllAsRead(String email);

    NotificationPreference getPreferences(String email);

    void updatePreferences(String email, NotificationPreference preferences);

    void sendEmail(String to, String subject, String content);

    void deleteNotification(Long id);
}
