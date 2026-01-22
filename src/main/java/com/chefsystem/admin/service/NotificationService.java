package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.*;
import com.chefsystem.admin.repository.*;
import com.chefsystem.security.AdminUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationTemplateRepository templateRepository;

    @Autowired
    private UserNotificationRepository userNotificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChefRepository chefRepository;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    // FR-10.1.1, FR-10.1.2, FR-10.1.3 Send Notifications
    public Notification createNotification(Notification notification) {
        notification.setCreatedBy(getCurrentUsername());
        notification.setStatus(Notification.NotificationStatus.PENDING);

        if (notification.getScheduledAt() != null && notification.getScheduledAt().isAfter(LocalDateTime.now())) {
            notification.setStatus(Notification.NotificationStatus.SCHEDULED);
        }

        Notification saved = notificationRepository.save(notification);

        // Send immediately if not scheduled
        if (notification.getScheduledAt() == null || notification.getScheduledAt().isBefore(LocalDateTime.now())) {
            sendNotification(saved.getId());
        }

        return saved;
    }

    // FR-10.1.4 Send based on type
    public void sendNotification(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        notification.setStatus(Notification.NotificationStatus.SENDING);
        notificationRepository.save(notification);

        List<User> recipients = getRecipients(notification);

        int successCount = 0;
        int failureCount = 0;

        for (User user : recipients) {
            try {
                switch (notification.getType()) {
                    case EMAIL:
                        sendEmail(user, notification.getTitle(), notification.getMessage());
                        break;
                    case SMS:
                        sendSMS(user, notification.getMessage());
                        break;
                    case IN_APP:
                        sendInAppNotification(user, notification);
                        break;
                }
                successCount++;
            } catch (Exception e) {
                failureCount++;
            }
        }

        notification.setSuccessCount(successCount);
        notification.setFailureCount(failureCount);
        notification.setSentAt(LocalDateTime.now());

        if (failureCount == 0) {
            notification.setStatus(Notification.NotificationStatus.SENT);
        } else if (successCount == 0) {
            notification.setStatus(Notification.NotificationStatus.FAILED);
            notification.setFailureReason("All deliveries failed");
        } else {
            notification.setStatus(Notification.NotificationStatus.PARTIALLY_SENT);
        }

        notificationRepository.save(notification);
    }

    private List<User> getRecipients(Notification notification) {
        switch (notification.getTarget()) {
            case ALL_USERS:
                return userRepository.findAll();
            case SPECIFIC_USERS:
                return parseRecipientIds(notification.getRecipientIds());
            case ALL_CHEFS:
                return chefRepository.findAll().stream()
                        .map(Chef::getUser)
                        .collect(Collectors.toList());
            case SPECIFIC_CHEFS:
                List<Long> chefIds = Arrays.stream(notification.getRecipientIds().split(","))
                        .map(String::trim)
                        .map(Long::parseLong)
                        .collect(Collectors.toList());
                return chefRepository.findAllById(chefIds).stream()
                        .map(Chef::getUser)
                        .collect(Collectors.toList());
            default:
                return List.of();
        }
    }

    private List<User> parseRecipientIds(String recipientIds) {
        if (recipientIds == null || recipientIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = Arrays.stream(recipientIds.split(","))
                .map(String::trim)
                .map(Long::parseLong)
                .collect(Collectors.toList());
        return userRepository.findAllById(ids);
    }

    // FR-10.1.5 Email
    private void sendEmail(User user, String subject, String body) {
        if (mailSender == null) {
            throw new RuntimeException("Email service not configured");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(user.getEmail());
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }

    // FR-10.1.6 SMS (Placeholder - integrate with SMS provider)
    private void sendSMS(User user, String message) {
        // TODO: Integrate with SMS provider (Twilio, AWS SNS, etc.)
        // For now, log the SMS
        System.out
                .println("SMS to " + (user.getPhoneNumber() != null ? user.getPhoneNumber() : "N/A") + ": " + message);
    }

    // FR-10.1.7 In-App
    private void sendInAppNotification(User user, Notification notification) {
        UserNotification userNotification = new UserNotification();
        userNotification.setUser(user);
        userNotification.setNotification(notification);
        userNotification.setTitle(notification.getTitle());
        userNotification.setMessage(notification.getMessage());
        userNotification.setType(notification.getType());
        userNotificationRepository.save(userNotification);
    }

    // FR-10.1.10-10.1.12 Automated Notifications
    public void sendAutomatedNotification(String templateKey, User user, Map<String, String> placeholders) {
        NotificationTemplate template = templateRepository.findByTemplateKey(templateKey)
                .orElse(null);

        if (template == null || !template.isActive()) {
            return;
        }

        String title = replacePlaceholders(template.getTitle(), placeholders);
        String message = replacePlaceholders(template.getContent(), placeholders);

        Notification notification = new Notification();
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(template.getType());
        notification.setTarget(Notification.NotificationTarget.SPECIFIC_USERS);
        notification.setRecipientIds(user.getId().toString());
        notification.setAutomated(true);
        notification.setCreatedBy("System");

        createNotification(notification);
    }

    private String replacePlaceholders(String text, Map<String, String> placeholders) {
        String result = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return result;
    }

    // FR-10.1.14 History
    public List<Notification> getNotificationHistory() {
        return notificationRepository.findTop50ByOrderByCreatedAtDesc();
    }

    // FR-10.1.15 Retry Failed
    public void retryNotification(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        notification.setStatus(Notification.NotificationStatus.PENDING);
        notification.setFailureReason(null);
        notificationRepository.save(notification);

        sendNotification(notificationId);
    }

    // FR-10.1.16 Template Management
    public List<NotificationTemplate> getAllTemplates() {
        return templateRepository.findAll();
    }

    public NotificationTemplate saveTemplate(NotificationTemplate template) {
        return templateRepository.save(template);
    }

    public void deleteTemplate(Long id) {
        templateRepository.deleteById(id);
    }

    private String getCurrentUsername() {
        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof AdminUserDetails) {
                return ((AdminUserDetails) principal).getUsername();
            }
        } catch (Exception e) {
            // Ignore
        }
        return "System";
    }
}
