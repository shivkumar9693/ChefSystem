package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserBookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
