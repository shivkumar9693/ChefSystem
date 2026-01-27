package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.Dispute;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DisputeRepository extends JpaRepository<Dispute, Long> {
    List<Dispute> findByStatus(Dispute.DisputeStatus status);

    List<Dispute> findByCustomerId(Long customerId);

    List<Dispute> findByBooking_Chef_Email(String chefEmail);
}
