package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.AdminNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface AdminNotificationRepository extends JpaRepository<AdminNotification, Long> {
    List<AdminNotification> findByStatusOrderByCreatedAtDesc(AdminNotification.NotificationStatus status);

    List<AdminNotification> findByScheduledAtBeforeAndStatus(LocalDateTime time,
            AdminNotification.NotificationStatus status);

    List<AdminNotification> findTop50ByOrderByCreatedAtDesc();
}
