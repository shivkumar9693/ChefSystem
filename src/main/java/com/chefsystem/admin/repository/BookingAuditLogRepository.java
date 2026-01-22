package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.BookingAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingAuditLogRepository extends JpaRepository<BookingAuditLog, Long> {
    List<BookingAuditLog> findByBookingIdOrderByCreatedAtDesc(Long bookingId);
}
