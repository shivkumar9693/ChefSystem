package com.chefsystem.service;

import com.chefsystem.dto.ChefEarningsDTO;
import com.chefsystem.entity.ChefPayoutSettings;
import com.chefsystem.entity.ChefTransaction;
import java.math.BigDecimal;
import java.util.List;

public interface ChefPayoutService {
    ChefEarningsDTO getEarningsSummary(String chefEmail);

    List<ChefTransaction> getTransactionHistory(String chefEmail);

    ChefPayoutSettings getPayoutSettings(String chefEmail);

    ChefPayoutSettings updatePayoutSettings(String chefEmail, ChefPayoutSettings settings);

    void requestPayout(String chefEmail, BigDecimal amount);
}
