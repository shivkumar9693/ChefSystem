package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.ContentVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ContentVersionRepository extends JpaRepository<ContentVersion, Long> {
    List<ContentVersion> findByPageKeyOrderByVersionDesc(String pageKey);
}
