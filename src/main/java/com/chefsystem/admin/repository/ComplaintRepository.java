package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    long countByChefId(Long chefId);
}
