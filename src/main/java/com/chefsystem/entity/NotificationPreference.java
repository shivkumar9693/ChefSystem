package com.chefsystem.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "notification_preferences")
@Data
public class NotificationPreference {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chef_account_id", nullable = false, unique = true)
    private ChefAccount chef;

    // Delivery Channels
    private boolean emailEnabled = true;
    private boolean inAppEnabled = true;

    // Notification Types Toggles
    private boolean notifyBookingRequest = true;
    private boolean notifyBookingStatus = true;
    private boolean notifyPayment = true;
    private boolean notifyVerification = true;
    private boolean notifyReminders = true;
}
