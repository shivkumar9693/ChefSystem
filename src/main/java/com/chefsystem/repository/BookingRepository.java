package com.chefsystem.repository;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

        @Query("SELECT b FROM Booking b LEFT JOIN FETCH b.chef LEFT JOIN FETCH b.customer WHERE b.id = :id")
        java.util.Optional<Booking> findByIdWithDetails(@Param("id") Long id);

        @Query("SELECT b FROM Booking b WHERE b.chef.id = :chefId AND b.bookingDate = :date AND b.status IN :statuses")
        List<Booking> findActiveBookingsByChefAndDate(@Param("chefId") Long chefId,
                        @Param("date") LocalDate date,
                        @Param("statuses") List<BookingStatus> statuses);

        List<Booking> findByBookingDateAndStatus(LocalDate date, BookingStatus status);

        List<Booking> findByBookingDateAndStatusAndStartTimeBetweenAndPreStartReminderSentFalse(
                        LocalDate date, BookingStatus status, java.time.LocalTime start, java.time.LocalTime end);

        List<Booking> findByCustomerId(Long customerId);

        List<Booking> findByCustomerIdAndStatusNotIn(Long customerId, List<BookingStatus> statuses);

        List<Booking> findByChefId(Long chefId);

        List<Booking> findByChef_Email(String email, Sort sort);

        List<Booking> findByChef_EmailAndStatusIn(String email, List<BookingStatus> statuses, Sort sort);

        List<Booking> findByChef_EmailAndStatus(String email, BookingStatus status, Sort sort);

        // FR-8.1: Upcoming bookings for customer
        List<Booking> findByCustomer_IdAndStatusInOrderByBookingDateAscStartTimeAsc(Long customerId,
                        List<BookingStatus> statuses);

        // FR-8.2: Past bookings for customer
        List<Booking> findByCustomer_IdAndStatusInOrderByBookingDateDescStartTimeDesc(Long customerId,
                        List<BookingStatus> statuses);

        @Query("SELECT COUNT(b) FROM Booking b WHERE b.status = 'ACCEPTED'")
        long countActiveBookings();

        @Query("SELECT COUNT(b) FROM Booking b WHERE b.status = 'COMPLETED'")
        long countCompletedBookings();

        @Query("SELECT COUNT(b) FROM Booking b WHERE b.status = 'CANCELLED'")
        long countCancelledBookings();

        @Query("SELECT SUM(b.totalAmount) FROM Booking b WHERE b.status = 'COMPLETED'")
        BigDecimal calculateTotalRevenue();

        @Query("SELECT SUM(b.serviceFee) FROM Booking b WHERE b.status = 'COMPLETED'")
        BigDecimal calculateTotalCommission();

        @Query("SELECT  DATE(b.createdAt) as date, COUNT(b) FROM Booking b WHERE b.createdAt >= :startDate GROUP BY DATE(b.createdAt) ORDER BY date ASC")
        List<Object[]> findBookingTrends(@Param("startDate") LocalDateTime startDate);

        @Query("SELECT b FROM Booking b LEFT JOIN FETCH b.chef WHERE b.status IN ('COMPLETED', 'ACCEPTED')")
        List<Booking> findAllCompletedWithChef();

        List<Booking> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

        long countByChefId(Long chefId);

        long countByChefIdAndStatus(Long chefId, BookingStatus status);

        List<Booking> findByStatus(BookingStatus status);

        @Query("SELECT SUM(b.totalAmount - COALESCE(b.serviceFee, 0) - COALESCE(b.taxAmount, 0)) FROM Booking b WHERE b.chef.email = :email AND b.status = :status")
        BigDecimal calculateTotalEarningsForChef(@Param("email") String email, @Param("status") BookingStatus status);

        @Query("SELECT SUM(b.totalAmount - COALESCE(b.serviceFee, 0) - COALESCE(b.taxAmount, 0)) FROM Booking b WHERE b.chef.email = :email AND b.status IN :statuses")
        BigDecimal calculatePendingEarningsForChef(@Param("email") String email,
                        @Param("statuses") List<BookingStatus> statuses);
}
