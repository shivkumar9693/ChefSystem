package com.chefsystem.service;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.entity.AvailabilityStatus;
import com.chefsystem.entity.ChefAccount;
import com.chefsystem.repository.ChefAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChefDashboardService {

    private final BookingRepository bookingRepository;
    private final ChefAccountRepository chefAccountRepository;
    private final NotificationService notificationService;
    private final ChefBookingService chefBookingService;

    public List<Booking> getUpcomingBookings(String email) {
        return bookingRepository.findByChef_EmailAndStatusIn(
                email,
                Arrays.asList(BookingStatus.PENDING, BookingStatus.ACCEPTED, BookingStatus.IN_PROGRESS,
                        BookingStatus.SERVICE_DONE),
                Sort.by(Sort.Direction.ASC, "bookingDate", "startTime"));
    }

    public List<Booking> getPastBookings(String email) {
        return bookingRepository.findByChef_EmailAndStatusIn(
                email,
                Arrays.asList(BookingStatus.COMPLETED, BookingStatus.CANCELLED, BookingStatus.REJECTED),
                Sort.by(Sort.Direction.DESC, "bookingDate", "startTime"));
    }

    public Map<String, BigDecimal> getEarningsSummary(String email) {
        // This would normally call a specialized repository or service
        Map<String, BigDecimal> summary = new HashMap<>();
        // For now, returning zeros - would need calculation logic based on Transaction
        // or Booking
        summary.put("totalRevenue", BigDecimal.ZERO);
        summary.put("pending", BigDecimal.ZERO);
        summary.put("withdrawable", BigDecimal.ZERO);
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
    public void updateBookingStatus(Long bookingId, BookingStatus status, String chefEmail, boolean force,
            String reason) {
        chefBookingService.updateBookingStatus(bookingId, status, chefEmail, force, reason);
    }

    public ChefAccount getChefProfile(String email) {
        return chefAccountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found"));
    }
}
