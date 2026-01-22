package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.Cuisine;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CuisineRepository extends JpaRepository<Cuisine, Long> {
    List<Cuisine> findAllByOrderByNameAsc();

    List<Cuisine> findByActiveTrue();
}
