package com.chefsystem.service.impl;

import com.chefsystem.entity.*;
import com.chefsystem.repository.*;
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
    private final CustomerRepository customerRepository;

    @Override
    @Transactional
    public void sendNotification(String recipientEmail, NotificationType type, String title, String message,
            String actionUrl) {
        String email = recipientEmail.toLowerCase().trim();

        ChefAccount chef = chefAccountRepository.findByEmail(email).orElse(null);
        Customer customer = (chef == null) ? customerRepository.findAllByEmail(email).stream().findFirst().orElse(null)
                : null;

        if (chef == null && customer == null) {
            return;
        }

        Notification notification = new Notification();
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setActionUrl(actionUrl);

        if (chef != null) {
            notification.setRecipient(chef);
        } else {
            notification.setCustomer(customer);
        }

        notificationRepository.save(notification);

        // Send Email
        // Only send if preference allows (default true for critical types like
        // ALERTS/BOOKINGS)
        // Simplified: Always send for this task as requested by user ("also implement
        // when any... chef get mail")
        sendEmail(recipientEmail, title, message, actionUrl);
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private org.springframework.mail.javamail.JavaMailSender mailSender;

    @org.springframework.beans.factory.annotation.Value("${spring.mail.properties.mail.from:noreply@chefservice.in}")
    private String fromEmail;

    private void sendEmail(String to, String subject, String body, String link) {
        if (mailSender == null)
            return; // Skip if no mail config

        try {
            jakarta.mail.internet.MimeMessage mimeMessage = mailSender.createMimeMessage();
            org.springframework.mail.javamail.MimeMessageHelper helper = new org.springframework.mail.javamail.MimeMessageHelper(
                    mimeMessage, true, "UTF-8");

            helper.setTo(to);
            helper.setFrom(fromEmail);
            helper.setSubject(subject + " - ChefSystem");

            String htmlContent = com.chefsystem.util.EmailTemplates.getNotificationTemplate(subject, body,
                    "View Details", link);
            helper.setText(htmlContent, true);
            mailSender.send(mimeMessage);
        } catch (Exception e) {
            // Logs
            System.err.println("Failed to send email to " + to + ": " + e.getMessage());
        }
    }

    @Override
    public List<Notification> getNotifications(String email) {
        List<Notification> chefNotes = notificationRepository.findByRecipient_EmailOrderByCreatedAtDesc(email);
        List<Notification> custNotes = notificationRepository.findByCustomer_EmailOrderByCreatedAtDesc(email);
        chefNotes.addAll(custNotes);
        chefNotes.sort(java.util.Comparator.comparing(Notification::getCreatedAt).reversed());
        return chefNotes;
    }

    @Override
    public long getUnreadCount(String email) {
        return notificationRepository.countByRecipient_EmailAndIsReadFalse(email) +
                notificationRepository.countByCustomer_EmailAndIsReadFalse(email);
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.setRead(true);
            notificationRepository.save(n);
        });
    }

    @Override
    @Transactional
    public void markAllAsRead(String email) {
        List<Notification> unreadChef = notificationRepository.findByRecipient_EmailOrderByCreatedAtDesc(email);
        unreadChef.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unreadChef);

        List<Notification> unreadCust = notificationRepository.findByCustomer_EmailOrderByCreatedAtDesc(email);
        unreadCust.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unreadCust);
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

    @Override
    public void sendEmail(String to, String subject, String content) {
        sendEmail(to, subject, content, null);
    }

    @Override
    @Transactional
    public void deleteNotification(Long id) {
        notificationRepository.deleteById(id);
    }
}
