package com.chefsystem.admin.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class DashboardStatsDTO {
    private long totalUsers;
    private long totalChefs;
    private long activeBookings;
    private long completedBookings;
    private long cancelledBookings;
    private BigDecimal totalRevenue;
    private BigDecimal adminCommission;
    private BigDecimal pendingPayouts;

    // Charts Data
    private Map<String, Long> cuisineDemand;
    private Map<String, Long> bookingTrends; // Date -> Count

    public DashboardStatsDTO(long totalUsers, long totalChefs, long activeBookings,
            long completedBookings, long cancelledBookings,
            BigDecimal totalRevenue, BigDecimal adminCommission,
            BigDecimal pendingPayouts) {
        this.totalUsers = totalUsers;
        this.totalChefs = totalChefs;
        this.activeBookings = activeBookings;
        this.completedBookings = completedBookings;
        this.cancelledBookings = cancelledBookings;
        this.totalRevenue = totalRevenue != null ? totalRevenue : BigDecimal.ZERO;
        this.adminCommission = adminCommission != null ? adminCommission : BigDecimal.ZERO;
        this.pendingPayouts = pendingPayouts != null ? pendingPayouts : BigDecimal.ZERO;
    }

    // Getters
    public long getTotalUsers() {
        return totalUsers;
    }

    public long getTotalChefs() {
        return totalChefs;
    }

    public long getActiveBookings() {
        return activeBookings;
    }

    public long getCompletedBookings() {
        return completedBookings;
    }

    public long getCancelledBookings() {
        return cancelledBookings;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public BigDecimal getAdminCommission() {
        return adminCommission;
    }

    public BigDecimal getPendingPayouts() {
        return pendingPayouts;
    }

    public Map<String, Long> getCuisineDemand() {
        return cuisineDemand;
    }

    public void setCuisineDemand(Map<String, Long> cuisineDemand) {
        this.cuisineDemand = cuisineDemand;
    }

    public Map<String, Long> getBookingTrends() {
        return bookingTrends;
    }

    public void setBookingTrends(Map<String, Long> bookingTrends) {
        this.bookingTrends = bookingTrends;
    }
}
