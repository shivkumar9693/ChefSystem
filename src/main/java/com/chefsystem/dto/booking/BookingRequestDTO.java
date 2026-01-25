package com.chefsystem.dto.booking;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class BookingRequestDTO {
    private Long chefId;
    private LocalDate date;
    private LocalTime startTime;
    private Integer hours;
    private String specialRequests;
    private Double latitude;
    private Double longitude;
}
