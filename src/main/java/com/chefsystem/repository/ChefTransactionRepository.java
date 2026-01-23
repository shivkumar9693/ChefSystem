package com.chefsystem.repository;

import com.chefsystem.entity.ChefTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChefTransactionRepository extends JpaRepository<ChefTransaction, Long> {
    List<ChefTransaction> findByChef_IdOrderByCreatedAtDesc(Long chefId);

    @org.springframework.data.jpa.repository.Query("SELECT SUM(t.amount) FROM ChefTransaction t WHERE t.chef.id = :chefId AND t.type = 'DEBIT' AND t.status != 'FAILED'")
    java.math.BigDecimal sumDebitsByChefId(Long chefId);
}
