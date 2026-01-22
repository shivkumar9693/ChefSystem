package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.Booking;
import com.chefsystem.admin.entity.CommissionRule;
import com.chefsystem.admin.repository.CommissionRuleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class CommissionService {

    @Autowired
    private CommissionRuleRepository ruleRepository;

    private static final BigDecimal DEFAULT_GLOBAL_RATE = new BigDecimal("10.00"); // 10%

    public BigDecimal calculateCommission(Booking booking) {
        BigDecimal rate = getApplicableRate(booking);
        return booking.getAmount().multiply(rate).divide(new BigDecimal("100"));
    }

    public BigDecimal getApplicableRate(Booking booking) {
        // 1. Check Chef Specific Rule
        return ruleRepository
                .findByTypeAndTargetIdAndActiveTrue(CommissionRule.RuleType.CHEF, booking.getChef().getId())
                .map(CommissionRule::getPercentage)
                // 2. Check Promo Rule (Simplified: Just take first active promo if any logic
                // matched, generic here)
                // .or(() ->
                // ruleRepository.findByTypeAndActiveTrue(CommissionRule.RuleType.PROMO).map(CommissionRule::getPercentage))
                // 3. Global Rule
                .or(() -> ruleRepository.findByTypeAndActiveTrue(CommissionRule.RuleType.GLOBAL)
                        .map(CommissionRule::getPercentage))
                // 4. Hardcoded Default
                .orElse(DEFAULT_GLOBAL_RATE);
    }

    public void setGlobalRate(BigDecimal rate) {
        CommissionRule rule = ruleRepository.findByTypeAndActiveTrue(CommissionRule.RuleType.GLOBAL)
                .orElseGet(() -> {
                    CommissionRule r = new CommissionRule();
                    r.setType(CommissionRule.RuleType.GLOBAL);
                    return r;
                });
        rule.setPercentage(rate);
        ruleRepository.save(rule);
    }
}
