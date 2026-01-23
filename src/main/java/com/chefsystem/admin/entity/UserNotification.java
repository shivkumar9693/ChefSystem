package com.chefsystem.admin.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "admin_user_notifications")
public class UserNotification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notification_id")
    private AdminNotification notification;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String message;

    @Column(name = "is_read")
    private boolean read = false;

    @Enumerated(EnumType.STRING)
    private AdminNotification.NotificationType type;

    // Getters and Setters
    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public AdminNotification getNotification() {
        return notification;
    }

    public void setNotification(AdminNotification notification) {
        this.notification = notification;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public AdminNotification.NotificationType getType() {
        return type;
    }

    public void setType(AdminNotification.NotificationType type) {
        this.type = type;
    }
}
