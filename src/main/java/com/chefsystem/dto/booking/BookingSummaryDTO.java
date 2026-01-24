package com.chefsystem.dto.booking;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class BookingSummaryDTO {
    private BigDecimal hourlyRate;
    private Integer hours;
    private BigDecimal subTotal;
    private BigDecimal serviceFee;
    private BigDecimal tax;
    private BigDecimal totalAmount;
    private String currency; // "USD"
}
