package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.ReportSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReportScheduleRepository extends JpaRepository<ReportSchedule, Long> {
    List<ReportSchedule> findByActiveTrue();
}
