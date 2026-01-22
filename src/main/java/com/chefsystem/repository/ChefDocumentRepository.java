package com.chefsystem.repository;

import com.chefsystem.entity.ChefDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChefDocumentRepository extends JpaRepository<ChefDocument, Long> {
    List<ChefDocument> findByChefId(Long chefId);
}
