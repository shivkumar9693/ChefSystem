package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.ContentAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentAuditLogRepository extends JpaRepository<ContentAuditLog, Long> {
}
