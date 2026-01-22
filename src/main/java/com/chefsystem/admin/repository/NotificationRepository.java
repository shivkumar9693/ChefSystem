package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByStatusOrderByCreatedAtDesc(Notification.NotificationStatus status);

    List<Notification> findByScheduledAtBeforeAndStatus(LocalDateTime time, Notification.NotificationStatus status);

    List<Notification> findTop50ByOrderByCreatedAtDesc();
}
