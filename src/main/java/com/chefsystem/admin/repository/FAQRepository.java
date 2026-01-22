package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.FAQ;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FAQRepository extends JpaRepository<FAQ, Long> {
    List<FAQ> findAllByOrderByDisplayOrderAsc();

    List<FAQ> findByActiveTrueOrderByDisplayOrderAsc();
}
