package com.chefsystem.repository;

import com.chefsystem.entity.AuthAuditLog;
import com.chefsystem.entity.AdminUser;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthAuditLogRepository extends JpaRepository<AuthAuditLog, Long> {
  List<AuthAuditLog> findTop20ByAdminUserOrderByCreatedAtDesc(AdminUser adminUser);
  List<AuthAuditLog> findTop50ByOrderByCreatedAtDesc();
}

