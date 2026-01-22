package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.UserAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserAuditLogRepository extends JpaRepository<UserAuditLog, Long> {
    List<UserAuditLog> findByTargetUserEmailOrderByCreatedAtDesc(String email);
}
