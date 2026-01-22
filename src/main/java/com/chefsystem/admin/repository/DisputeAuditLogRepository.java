package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.DisputeAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DisputeAuditLogRepository extends JpaRepository<DisputeAuditLog, Long> {
    List<DisputeAuditLog> findByDisputeIdOrderByCreatedAtDesc(Long disputeId);
}
