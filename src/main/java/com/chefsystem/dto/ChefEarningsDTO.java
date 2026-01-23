package com.chefsystem.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class ChefEarningsDTO {
    private BigDecimal totalRevenue; // Lifetime Earnings
    private BigDecimal pending; // In Progress / Not yet cleared
    private BigDecimal withdrawable; // Available for payout
    private BigDecimal withdrawn; // Already paid out
}
