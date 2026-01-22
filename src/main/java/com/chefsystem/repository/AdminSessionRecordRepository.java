package com.chefsystem.repository;

import com.chefsystem.entity.AdminSessionRecord;
import com.chefsystem.entity.AdminUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminSessionRecordRepository extends JpaRepository<AdminSessionRecord, Long> {
  Optional<AdminSessionRecord> findBySessionId(String sessionId);
  List<AdminSessionRecord> findByAdminUserAndActiveTrueOrderByLastSeenAtDesc(AdminUser adminUser);
}

