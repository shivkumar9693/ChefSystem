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
    private AdminNotificationRepository notificationRepository;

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

    @Autowired(required = false)
    private com.chefsystem.service.NotificationService chefAppNotificationService;

    @Autowired
    private com.chefsystem.repository.ChefAccountRepository chefAccountRepository;

    // FR-10.1.1, FR-10.1.2, FR-10.1.3 Send Notifications
    public AdminNotification createNotification(AdminNotification notification) {
        try {
            notification.setCreatedBy(getCurrentUsername());
            notification.setStatus(AdminNotification.NotificationStatus.PENDING);

            if (notification.getScheduledAt() != null && notification.getScheduledAt().isAfter(LocalDateTime.now())) {
                notification.setStatus(AdminNotification.NotificationStatus.SCHEDULED);
            }

            AdminNotification saved = notificationRepository.save(notification);

            // Send immediately if not scheduled
            if (notification.getScheduledAt() == null || notification.getScheduledAt().isBefore(LocalDateTime.now())) {
                try {
                    sendNotification(saved.getId());
                } catch (Exception e) {
                    System.err.println("Error in sendNotification (async call): " + e.getMessage());
                    e.printStackTrace();
                }
            }
            return saved;
        } catch (Exception e) {
            System.err.println("CRITICAL ERROR in createNotification: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    // FR-10.1.4 Send based on type
    public void sendNotification(Long notificationId) {
        AdminNotification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        try {
            notification.setStatus(AdminNotification.NotificationStatus.SENDING);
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
                    System.err
                            .println("Failed to send notification to user " + user.getEmail() + ": " + e.getMessage());
                }
            }

            notification.setSuccessCount(successCount);
            notification.setFailureCount(failureCount);
            notification.setSentAt(LocalDateTime.now());

            if (failureCount == 0) {
                notification.setStatus(AdminNotification.NotificationStatus.SENT);
            } else if (successCount == 0) {
                notification.setStatus(AdminNotification.NotificationStatus.FAILED);
                notification.setFailureReason("All deliveries failed");
            } else {
                notification.setStatus(AdminNotification.NotificationStatus.PARTIALLY_SENT);
            }

            notificationRepository.save(notification);
        } catch (Exception e) {
            System.err.println("CRITICAL ERROR in sendNotification logic: " + e.getMessage());
            e.printStackTrace();
            notification.setStatus(AdminNotification.NotificationStatus.FAILED);
            notification.setFailureReason("System Error: " + e.getMessage());
            notificationRepository.save(notification);
        }
    }

    // Re-enabling Bridge Logic
    private void sendInAppNotification(User user, AdminNotification notification) {
        // 1. Save to Admin's UserNotification table (standard behavior)
        UserNotification userNotification = new UserNotification();
        userNotification.setUser(user);
        userNotification.setNotification(notification);
        userNotification.setTitle(notification.getTitle());
        userNotification.setMessage(notification.getMessage());
        userNotification.setType(notification.getType());
        userNotificationRepository.save(userNotification);

        // 2. Try to bridge to Chef Portal if the user has a linked Chef Account
        try {
            if (user != null && chefAppNotificationService != null) {
                if (chefAccountRepository == null) {
                    // Log once or ignore
                } else {
                    // Check if this user email corresponds to a Chef Account
                    chefAccountRepository.findByEmail(user.getEmail()).ifPresent(chefAccount -> {
                        try {
                            // Map Admin Notification Type to Chef Notification Type
                            // Use SYSTEM_ALERT for general Admin messages
                            com.chefsystem.entity.NotificationType chefType = com.chefsystem.entity.NotificationType.SYSTEM_ALERT;
                            chefAppNotificationService.sendNotification(
                                    chefAccount.getEmail(),
                                    chefType,
                                    notification.getTitle(),
                                    notification.getMessage(),
                                    null);
                            System.out.println(
                                    "DEBUG: Bridged Admin Notification to Chef Portal for: " + user.getEmail());
                        } catch (Exception innerEx) {
                            System.err.println("Error sending notification to chef service: " + innerEx.getMessage());
                        }
                    });
                }
            }
        } catch (

        Exception e) {
            System.err.println("Error bridging notification to chef portal (Global Catch): " + e.getMessage());
        }
    }

    private List<User> getRecipients(AdminNotification notification) {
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
                if (notification.getRecipientIds() == null || notification.getRecipientIds().trim().isEmpty()) {
                    return List.of();
                }
                List<Long> chefIds = Arrays.stream(notification.getRecipientIds().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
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
        // NOTE: User requested isolation of channels. Email notifications should NOT
        // auto-appear in dashboard.
        // Dashboard notifications are handled exclusively via IN_APP type.

        if (mailSender == null) {
            System.out.println("SIMULATION: Sending Email to " + user.getEmail() + " | Subject: " + subject);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(user.getEmail());
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("SMTP Error (Switching to Simulation): " + e.getMessage());
            System.out.println("SIMULATION: Sending Email to " + user.getEmail() + " | Subject: " + subject);
        }
    }

    // FR-10.1.6 SMS (Placeholder - integrate with SMS provider)
    private void sendSMS(User user, String message) {
        // TODO: Integrate with SMS provider (Twilio, AWS SNS, etc.)
        // For now, log the SMS
        System.out
                .println("SMS to " + (user.getPhoneNumber() != null ? user.getPhoneNumber() : "N/A") + ": " + message);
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

        AdminNotification notification = new AdminNotification();
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(template.getType());
        notification.setTarget(AdminNotification.NotificationTarget.SPECIFIC_USERS);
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
    public List<AdminNotification> getNotificationHistory() {
        return notificationRepository.findTop50ByOrderByCreatedAtDesc();
    }

    // FR-10.1.15 Retry Failed
    public void retryNotification(Long notificationId) {
        AdminNotification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        notification.setStatus(AdminNotification.NotificationStatus.PENDING);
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
