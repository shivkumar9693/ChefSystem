package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.Chef;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface ChefRepository extends JpaRepository<Chef, Long> {

    @Query("SELECT c FROM Chef c ORDER BY c.totalEarnings DESC")
    List<Chef> findTopPerformingChefsByRevenue();

    @Query("SELECT c FROM Chef c ORDER BY c.rating DESC")
    List<Chef> findTopPerformingChefsByRating();

    List<Chef> findByStatus(com.chefsystem.admin.entity.ChefStatus status);

    Chef findByUserId(Long userId);

}
