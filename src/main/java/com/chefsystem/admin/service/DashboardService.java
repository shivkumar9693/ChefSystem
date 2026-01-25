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
        stats.setBookingTrends(getBookingTrendsData());

        return stats;
    }

    private Map<String, Long> getCuisineDemandData() {
        Map<String, Long> demandMap = new HashMap<>();
        List<com.chefsystem.entity.Booking> bookings = bookingRepository.findAllCompletedWithChef();

        for (com.chefsystem.entity.Booking booking : bookings) {
            if (booking.getChef() != null && booking.getChef().getSpecialties() != null) {
                String[] specialties = booking.getChef().getSpecialties().split(",");
                for (String s : specialties) {
                    String cuisine = s.trim();
                    if (!cuisine.isEmpty()) {
                        demandMap.put(cuisine, demandMap.getOrDefault(cuisine, 0L) + 1);
                    }
                }
            }
        }

        // Return top 5 for cleaner chart
        return demandMap.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .collect(java.util.stream.Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        java.util.LinkedHashMap::new));
    }

    private Map<String, Long> getBookingTrendsData() {
        Map<String, Long> trends = new java.util.LinkedHashMap<>();
        // Last 7 days
        java.time.LocalDateTime sevenDaysAgo = java.time.LocalDateTime.now().minusDays(7);
        try {
            List<Object[]> results = bookingRepository.findBookingTrends(sevenDaysAgo);
            for (Object[] row : results) {
                // row[0] is Date, row[1] is Count
                String dateStr = row[0].toString();
                Long count = ((Number) row[1]).longValue();
                trends.put(dateStr, count);
            }
        } catch (Exception e) {
            e.printStackTrace();
            // Fallback empty
        }
        return trends;
    }
}
