package com.chefsystem.repository;

import com.chefsystem.entity.ChefAvailabilitySlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ChefAvailabilitySlotRepository extends JpaRepository<ChefAvailabilitySlot, Long> {

        List<ChefAvailabilitySlot> findByChefIdAndDate(Long chefId, LocalDate date);

        List<ChefAvailabilitySlot> findByChefIdAndDateBetween(Long chefId, LocalDate startDate, LocalDate endDate);

        // Find custom overlaps for validation
        @Query("SELECT s FROM ChefAvailabilitySlot s WHERE s.chef.id = :chefId AND s.date = :date AND " +
                        "((s.startTime < :endTime AND s.endTime > :startTime))")
        List<ChefAvailabilitySlot> findOverlappingSlots(@Param("chefId") Long chefId,
                        @Param("date") LocalDate date,
                        @Param("startTime") java.time.LocalTime startTime,
                        @Param("endTime") java.time.LocalTime endTime);

        List<ChefAvailabilitySlot> findByBookingId(Long bookingId);

        // For cleaning up
        void deleteByChefIdAndDate(Long chefId, LocalDate date);
}
