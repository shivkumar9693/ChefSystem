package com.chefsystem.admin.service;

import com.chefsystem.admin.dto.DashboardStatsDTO;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.admin.repository.ChefRepository;
import com.chefsystem.admin.repository.PayoutRepository;
import com.chefsystem.admin.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ChefRepository chefRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private PayoutRepository payoutRepository;

    public DashboardStatsDTO getDashboardStats() {
        long totalUsers = userRepository.countCustomers();
        long totalChefs = chefRepository.count();
        long activeBookings = bookingRepository.countActiveBookings();
        long completedBookings = bookingRepository.countCompletedBookings();
        long cancelledBookings = bookingRepository.countCancelledBookings();
        BigDecimal totalRevenue = bookingRepository.calculateTotalRevenue();
        BigDecimal adminCommission = bookingRepository.calculateTotalCommission();
        BigDecimal pendingPayouts = payoutRepository.calculatePendingPayouts();

        DashboardStatsDTO stats = new DashboardStatsDTO(
                totalUsers, totalChefs, activeBookings, completedBookings,
                cancelledBookings, totalRevenue, adminCommission, pendingPayouts);

        // Load Chart Data
        stats.setCuisineDemand(getCuisineDemandData());
        // Trends logic would need date manipulation, keeping simple for DTO population

        return stats;
    }

    private Map<String, Long> getCuisineDemandData() {
        // Note: Logic disabled during migration as cuisine type moved to Chef entity
        // from Booking.
        // List<Object[]> results = bookingRepository.findCuisineDemand();
        Map<String, Long> demandMap = new HashMap<>();
        // Mock or Future implementation:
        // demandMap.put("Italian", 10L);
        return demandMap;
    }
}
