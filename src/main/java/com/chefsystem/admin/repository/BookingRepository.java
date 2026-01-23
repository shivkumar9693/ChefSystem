package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.Booking;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.status = 'CONFIRMED'")
    long countActiveBookings();

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.status = 'COMPLETED'")
    long countCompletedBookings();

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.status = 'CANCELLED'")
    long countCancelledBookings();

    @Query("SELECT SUM(b.amount) FROM Booking b WHERE b.status = 'COMPLETED'")
    BigDecimal calculateTotalRevenue();

    @Query("SELECT SUM(b.adminCommission) FROM Booking b WHERE b.status = 'COMPLETED'")
    BigDecimal calculateTotalCommission();

    @Query("SELECT b.cuisineType, COUNT(b) as count FROM Booking b GROUP BY b.cuisineType")
    List<Object[]> findCuisineDemand();

    @Query("SELECT b.createdAt, COUNT(b) FROM Booking b WHERE b.createdAt >= :startDate GROUP BY b.createdAt")
    List<Object[]> findBookingTrends(@Param("startDate") LocalDateTime startDate);

    // For Reporting
    List<Booking> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    // For Chef Metrics
    long countByChefId(Long chefId);

    long countByChefIdAndStatus(Long chefId, Booking.BookingStatus status);

    // For Admin Filtering (FR-5.1.3 - FR-5.1.6)
    // Using JpaSpecificationExecutor for complex dynamic filtering instead of fixed
    // methods
    List<Booking> findByStatus(Booking.BookingStatus status);

    // For Chef Dashboard (New Identity)
    List<Booking> findByChefAccountEmail(String email, Sort sort);

    List<Booking> findByChefAccountEmailAndStatusIn(String email, List<Booking.BookingStatus> statuses, Sort sort);

    List<Booking> findByChefAccountEmailAndStatus(String email, Booking.BookingStatus status, Sort sort);

    @Query("SELECT SUM(b.amount - COALESCE(b.adminCommission, 0)) FROM Booking b WHERE b.chefAccount.email = :email AND b.status = 'COMPLETED'")
    BigDecimal calculateTotalEarningsForChef(@Param("email") String email);

    @Query("SELECT SUM(b.amount - COALESCE(b.adminCommission, 0)) FROM Booking b WHERE b.chefAccount.email = :email AND b.status IN ('ACCEPTED', 'CONFIRMED', 'IN_PROGRESS')")
    BigDecimal calculatePendingEarningsForChef(@Param("email") String email);
}
