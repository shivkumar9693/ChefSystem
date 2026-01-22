package com.chefsystem.repository;

import com.chefsystem.entity.AdminUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {
  Optional<AdminUser> findByEmailIgnoreCase(String email);
  boolean existsByEmailIgnoreCase(String email);
}

