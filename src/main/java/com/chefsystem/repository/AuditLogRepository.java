package com.chefsystem.repository;

import com.chefsystem.entity.AuditLog;
import com.chefsystem.admin.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

        Page<AuditLog> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

        Page<AuditLog> findByEventCategoryOrderByCreatedAtDesc(
                        AuditLog.EventCategory category,
                        Pageable pageable);

        List<AuditLog> findByUserAndEventCategoryAndCreatedAtBetween(
                        User user,
                        AuditLog.EventCategory category,
                        LocalDateTime startDate,
                        LocalDateTime endDate);

        @Query("SELECT a FROM AuditLog a WHERE a.status = :status AND a.createdAt >= :since ORDER BY a.createdAt DESC")
        List<AuditLog> findRecentByStatus(AuditLog.EventStatus status, LocalDateTime since);

        @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.user = :user AND a.eventType = :eventType AND a.createdAt >= :since")
        long countUserEventsSince(User user, String eventType, LocalDateTime since);
}
