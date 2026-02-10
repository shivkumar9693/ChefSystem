package com.chefsystem.repository;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ChefAccountRepository extends JpaRepository<ChefAccount, Long>,
                org.springframework.data.jpa.repository.JpaSpecificationExecutor<ChefAccount> {
        Optional<ChefAccount> findByEmail(String email);

        Optional<ChefAccount> findByEmailIgnoreCase(String email);

        Optional<ChefAccount> findByPhone(String phone);

        boolean existsByEmailIgnoreCase(String email);

        boolean existsByPhone(String phone);

        @org.springframework.data.jpa.repository.Query(value = "SELECT ca.* " +
                        "FROM chef_accounts ca " +
                        "WHERE ca.latitude IS NOT NULL AND ca.longitude IS NOT NULL " +
                        "AND ca.account_status = 'APPROVED' " +
                        "AND (6371 * acos(least(1.0, cos(radians(:lat)) * cos(radians(ca.latitude)) * cos(radians(ca.longitude) - radians(:lng)) + sin(radians(:lat)) * sin(radians(ca.latitude))))) <= COALESCE(ca.service_radius_km, 20) "
                        +
                        "AND (6371 * acos(least(1.0, cos(radians(:lat)) * cos(radians(ca.latitude)) * cos(radians(ca.longitude) - radians(:lng)) + sin(radians(:lat)) * sin(radians(ca.latitude))))) <= :radius "
                        +
                        "ORDER BY (6371 * acos(least(1.0, cos(radians(:lat)) * cos(radians(ca.latitude)) * cos(radians(ca.longitude) - radians(:lng)) + sin(radians(:lat)) * sin(radians(ca.latitude))))) ASC", nativeQuery = true)
        java.util.List<ChefAccount> findNearbyChefs(@org.springframework.data.repository.query.Param("lat") Double lat,
                        @org.springframework.data.repository.query.Param("lng") Double lng,
                        @org.springframework.data.repository.query.Param("radius") Double radius);

        Page<ChefAccount> findByAccountStatus(ChefStatus status, Pageable pageable);
}
