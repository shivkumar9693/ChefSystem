package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.ContentPage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ContentPageRepository extends JpaRepository<ContentPage, Long> {
    Optional<ContentPage> findByPageKey(String pageKey);
}
