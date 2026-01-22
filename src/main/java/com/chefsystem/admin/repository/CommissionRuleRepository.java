package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.CommissionRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface CommissionRuleRepository extends JpaRepository<CommissionRule, Long> {
    Optional<CommissionRule> findByTypeAndActiveTrue(CommissionRule.RuleType type);

    Optional<CommissionRule> findByTypeAndTargetIdAndActiveTrue(CommissionRule.RuleType type, Long targetId);

    List<CommissionRule> findAllByActiveTrue();
}
