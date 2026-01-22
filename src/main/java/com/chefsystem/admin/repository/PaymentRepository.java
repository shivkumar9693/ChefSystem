package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.status = 'PENDING'")
    java.math.BigDecimal calculatePendingPayouts();

    @Query("SELECT p FROM Payment p WHERE p.booking.customer.id = :userId ORDER BY p.createdAt DESC")
    List<Payment> findByCustomerId(@Param("userId") Long userId);

    java.util.Optional<Payment> findByBookingId(Long bookingId);

    List<Payment> findByStatus(String status);
}
