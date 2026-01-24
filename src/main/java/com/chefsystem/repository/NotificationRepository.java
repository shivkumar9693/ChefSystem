package com.chefsystem.repository;

import com.chefsystem.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByRecipient_EmailOrderByCreatedAtDesc(String email);

    List<Notification> findByCustomer_EmailOrderByCreatedAtDesc(String email);

    long countByRecipient_EmailAndIsReadFalse(String email);

    long countByCustomer_EmailAndIsReadFalse(String email);
}
