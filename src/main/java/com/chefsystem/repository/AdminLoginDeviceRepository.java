package com.chefsystem.repository;

import com.chefsystem.entity.AdminLoginDevice;
import com.chefsystem.entity.AdminUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminLoginDeviceRepository extends JpaRepository<AdminLoginDevice, Long> {
  Optional<AdminLoginDevice> findByAdminUserAndDeviceHash(AdminUser adminUser, String deviceHash);
}

