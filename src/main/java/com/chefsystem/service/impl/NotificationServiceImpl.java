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
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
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

    private void sendEmail(String to, String subject, String body, String link) {
        if (mailSender == null)
            return; // Skip if no mail config

        try {
            jakarta.mail.internet.MimeMessage mimeMessage = mailSender.createMimeMessage();
            org.springframework.mail.javamail.MimeMessageHelper helper = new org.springframework.mail.javamail.MimeMessageHelper(
                    mimeMessage, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject + " - ChefSystem");

            String htmlContent = String.format(
                    "<html>" +
                            "<body style='font-family: \"Inter\", sans-serif; background-color: #f8fafc; padding: 20px;'>"
                            +
                            "  <div style='max-width: 600px; margin: 0 auto; background: white; padding: 30px; border-radius: 10px; box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1); border: 1px solid #e2e8f0;'>"
                            +
                            "    <h2 style='color: #4f46e5; margin-top: 0; font-size: 24px;'>%s</h2>" +
                            "    <p style='color: #334155; font-size: 16px; line-height: 1.6; margin: 20px 0;'>%s</p>" +
                            "    <div style='margin-top: 30px;'>" +
                            "      <a href='http://localhost:8080%s' style='display: inline-block; background-color: #4f46e5; color: white; padding: 12px 24px; text-decoration: none; border-radius: 6px; font-weight: 600; font-size: 16px;'>View Details</a>"
                            +
                            "    </div>" +
                            "    <hr style='margin-top: 30px; border: none; border-top: 1px solid #e2e8f0;'>" +
                            "    <p style='color: #94a3b8; font-size: 12px; margin-bottom: 0;'>&copy; 2026 ChefSystem. All rights reserved.</p>"
                            +
                            "  </div>" +
                            "</body>" +
                            "</html>",
                    subject, body, link != null ? link : "/dashboard");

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
        chefNotes.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
        return chefNotes;
    }

    @Override
    public long getUnreadCount(String email) {
        return notificationRepository.countByRecipient_EmailAndIsReadFalse(email) +
                notificationRepository.countByCustomer_EmailAndIsReadFalse(email);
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

    @Override
    public void sendEmail(String to, String subject, String content) {
        sendEmail(to, subject, content, null);
    }
}
