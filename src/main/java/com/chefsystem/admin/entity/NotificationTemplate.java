package com.chefsystem.admin.entity;

import com.chefsystem.admin.entity.AdminNotification;
import jakarta.persistence.*;

@Entity
@Table(name = "notification_templates")
public class NotificationTemplate extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String templateKey; // e.g., "BOOKING_CONFIRMED", "PAYMENT_SUCCESS"

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Enumerated(EnumType.STRING)
    private AdminNotification.NotificationType type;

    private boolean active = true;

    @Column(columnDefinition = "TEXT")
    private String placeholders; // e.g., "{userName}, {bookingId}"

    // Getters and Setters
    public String getTemplateKey() {
        return templateKey;
    }

    public void setTemplateKey(String templateKey) {
        this.templateKey = templateKey;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public AdminNotification.NotificationType getType() {
        return type;
    }

    public void setType(AdminNotification.NotificationType type) {
        this.type = type;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getPlaceholders() {
        return placeholders;
    }

    public void setPlaceholders(String placeholders) {
        this.placeholders = placeholders;
    }
}
