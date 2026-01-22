package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.ReportAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportAuditLogRepository extends JpaRepository<ReportAuditLog, Long> {
}
