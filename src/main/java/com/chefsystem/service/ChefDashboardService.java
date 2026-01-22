package com.chefsystem.service;

import com.chefsystem.admin.entity.Booking;
import com.chefsystem.admin.repository.BookingRepository;
import com.chefsystem.entity.AvailabilityStatus;
import com.chefsystem.entity.ChefAccount;
import com.chefsystem.repository.ChefAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChefDashboardService {

    private final BookingRepository bookingRepository;
    private final ChefAccountRepository chefAccountRepository;

    public List<Booking> getUpcomingBookings(String email) {
        return bookingRepository.findByChefAccountEmailAndStatusIn(
                email,
                Arrays.asList(
                        Booking.BookingStatus.PENDING,
                        Booking.BookingStatus.ACCEPTED,
                        Booking.BookingStatus.CONFIRMED,
                        Booking.BookingStatus.IN_PROGRESS),
                Sort.by(Sort.Direction.ASC, "scheduledDate"));
    }

    public List<Booking> getPastBookings(String email) {
        return bookingRepository.findByChefAccountEmailAndStatus(
                email,
                Booking.BookingStatus.COMPLETED,
                Sort.by(Sort.Direction.DESC, "scheduledDate"));
    }

    public Map<String, BigDecimal> getEarningsSummary(String email) {
        BigDecimal totalNet = bookingRepository.calculateTotalEarningsForChef(email);
        if (totalNet == null)
            totalNet = BigDecimal.ZERO;

        // MVP Logic: 10% is pending clearance, rest is withdrawable
        BigDecimal pending = totalNet.multiply(new BigDecimal("0.1"));
        BigDecimal withdrawable = totalNet.subtract(pending);

        Map<String, BigDecimal> summary = new HashMap<>();
        summary.put("totalRevenue", totalNet);
        summary.put("pending", pending);
        summary.put("withdrawable", withdrawable);

        return summary;
    }

    @Transactional
    public void toggleAvailability(String email, AvailabilityStatus status) {
        ChefAccount chef = chefAccountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found"));
        chef.setAvailabilityStatus(status);
        chefAccountRepository.save(chef);
    }

    @Transactional
    public void updateBookingStatus(Long bookingId, Booking.BookingStatus status, String chefEmail) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // Security check: Ensure booking belongs to this chef
        if (booking.getChefAccount() == null || !booking.getChefAccount().getEmail().equals(chefEmail)) {
            // Fallback for legacy chef linkage if needed, but for now strict
            throw new RuntimeException("Unauthorized Access to Booking");
        }

        // Enforce transitions (basic)
        // PENDING -> ACCEPTED -> CONFIRMED -> IN_PROGRESS -> COMPLETED
        // Any -> CANCELLED

        booking.setStatus(status);
        bookingRepository.save(booking);
    }

    public ChefAccount getChefProfile(String email) {
        return chefAccountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found"));
    }
}
