package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.AdminAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Long> {

    Page<AdminAuditLog> findByAdminEmailOrderByTimestampDesc(String adminEmail, Pageable pageable);

    Page<AdminAuditLog> findByTargetTypeAndTargetIdOrderByTimestampDesc(String targetType, Long targetId,
            Pageable pageable);

    List<AdminAuditLog> findTop50ByOrderByTimestampDesc();

    Page<AdminAuditLog> findByTimestampBetweenOrderByTimestampDesc(LocalDateTime start, LocalDateTime end,
            Pageable pageable);
}
