package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.SystemAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SystemAuditLogRepository extends JpaRepository<SystemAuditLog, Long> {
    List<SystemAuditLog> findAllByOrderByTimestampDesc();
}
