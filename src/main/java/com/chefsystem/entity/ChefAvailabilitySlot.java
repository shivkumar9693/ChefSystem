package com.chefsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "chef_availability_slots", indexes = {
        @Index(name = "idx_chef_date", columnList = "chef_id, slot_date"),
        @Index(name = "idx_slot_status", columnList = "is_booked")
})
@Data
public class ChefAvailabilitySlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chef_id", nullable = false)
    private ChefAccount chef;

    @Column(name = "slot_date", nullable = false)
    private LocalDate date;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "is_booked", nullable = false)
    private boolean isBooked = false;

    @Column(name = "booking_id")
    private Long bookingId; // Link to the booking if booked

    // Check if slot overlaps with another
    public boolean overlaps(ChefAvailabilitySlot other) {
        if (!this.date.equals(other.date))
            return false;
        return this.startTime.isBefore(other.endTime) && other.startTime.isBefore(this.endTime);
    }
}
