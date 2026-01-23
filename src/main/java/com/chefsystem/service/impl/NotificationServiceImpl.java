package com.chefsystem.service.impl;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.Notification;
import com.chefsystem.entity.NotificationPreference;
import com.chefsystem.entity.NotificationType;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.NotificationPreferenceRepository;
import com.chefsystem.repository.NotificationRepository;
import com.chefsystem.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final ChefAccountRepository chefAccountRepository;

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void sendNotification(String recipientEmail, NotificationType type, String title, String message,
            String actionUrl) {

        System.out.println("DEBUG: sendNotification called for " + recipientEmail + " type=" + type);

        ChefAccount chef = chefAccountRepository.findByEmail(recipientEmail).orElse(null);
        if (chef == null) {
            System.err.println("ERROR: Recipient not found for email: " + recipientEmail);
            // Let it throw exception so we catch it in the caller or just return
            throw new RuntimeException("Recipient not found: " + recipientEmail);
        }

        NotificationPreference prefs = preferenceRepository.findByChef_Email(recipientEmail)
                .orElseGet(() -> createDefaultPreferences(chef));

        System.out.println(
                "DEBUG: Prefs found. inApp=" + prefs.isInAppEnabled() + " shouldNotify=" + shouldNotify(prefs, type));

        if (shouldNotify(prefs, type)) {
            // In-App Notification
            System.out.println("DEBUG: Attempting to save notification...");
            // Force save for SYSTEM_ALERT or VERIFICATION_UPDATE (Admin generic)
            if (prefs.isInAppEnabled() || type == NotificationType.SYSTEM_ALERT
                    || type == NotificationType.VERIFICATION_UPDATE) {
                Notification notification = new Notification();
                notification.setRecipient(chef);
                notification.setType(type);
                notification.setTitle(title);
                notification.setMessage(message);
                notification.setActionUrl(actionUrl);
                notificationRepository.save(notification);
                System.out.println("DEBUG: Notification SAVED successfully to DB for " + recipientEmail);
            } else {
                System.out.println("DEBUG: Notification SKIPPED due to preferences (and not SYSTEM_ALERT)");
            }

            // Email Notification (Simulation)
            if (prefs.isEmailEnabled()) {
                System.out.println("Sending Email to " + recipientEmail + ": " + title + " - " + message);
            }
        } else {
            System.out.println("DEBUG: shouldNotify returned FALSE");
        }
    }

    @Override
    public List<Notification> getNotifications(String email) {
        return notificationRepository.findByRecipient_EmailOrderByCreatedAtDesc(email);
    }

    @Override
    public long getUnreadCount(String email) {
        return notificationRepository.countByRecipient_EmailAndIsReadFalse(email);
    }

    @Override
    public void markAsRead(Long notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.setRead(true);
            notificationRepository.save(n);
        });
    }

    @Override
    @Transactional
    public void markAllAsRead(String email) {
        List<Notification> unread = notificationRepository.findByRecipient_EmailOrderByCreatedAtDesc(email);
        unread.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unread);
    }

    @Override
    public NotificationPreference getPreferences(String email) {
        return preferenceRepository.findByChef_Email(email)
                .orElseGet(() -> {
                    ChefAccount chef = chefAccountRepository.findByEmail(email)
                            .orElseThrow(() -> new RuntimeException("Chef not found"));
                    return createDefaultPreferences(chef);
                });
    }

    @Override
    public void updatePreferences(String email, NotificationPreference newPrefs) {
        NotificationPreference existing = getPreferences(email);
        existing.setEmailEnabled(newPrefs.isEmailEnabled());
        existing.setInAppEnabled(newPrefs.isInAppEnabled());
        existing.setNotifyBookingRequest(newPrefs.isNotifyBookingRequest());
        existing.setNotifyBookingStatus(newPrefs.isNotifyBookingStatus());
        existing.setNotifyPayment(newPrefs.isNotifyPayment());
        existing.setNotifyVerification(newPrefs.isNotifyVerification());
        existing.setNotifyReminders(newPrefs.isNotifyReminders());
        preferenceRepository.save(existing);
    }

    private NotificationPreference createDefaultPreferences(ChefAccount chef) {
        NotificationPreference prefs = new NotificationPreference();
        prefs.setChef(chef);
        return preferenceRepository.save(prefs);
    }

    private boolean shouldNotify(NotificationPreference prefs, NotificationType type) {
        switch (type) {
            case BOOKING_REQUEST:
                return prefs.isNotifyBookingRequest();
            case BOOKING_ACCEPTED:
            case BOOKING_REJECTED:
                return prefs.isNotifyBookingStatus();
            case PAYMENT_RECEIVED:
                return prefs.isNotifyPayment();
            case VERIFICATION_UPDATE:
                return true; // Mandatory because used by Admin Bridge as System Alert surrogate
            case BOOKING_REMINDER:
                return prefs.isNotifyReminders();
            case SYSTEM_ALERT:
                return true; // Always notify system alerts
            default:
                return true;
        }
    }
}
