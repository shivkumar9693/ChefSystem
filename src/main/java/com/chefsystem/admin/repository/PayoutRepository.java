package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.Payout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;

public interface PayoutRepository extends JpaRepository<Payout, Long> {

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payout p WHERE p.status = 'PENDING'")
    BigDecimal calculatePendingPayouts();

    java.util.Optional<Payout> findByBookingId(Long bookingId);
}
