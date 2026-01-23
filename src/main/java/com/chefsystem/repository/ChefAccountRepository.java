package com.chefsystem.repository;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ChefAccountRepository extends JpaRepository<ChefAccount, Long> {
    Optional<ChefAccount> findByEmail(String email);

    Optional<ChefAccount> findByPhone(String phone);

    boolean existsByEmail(String email);

    Page<ChefAccount> findByAccountStatus(ChefStatus status, Pageable pageable);
}
