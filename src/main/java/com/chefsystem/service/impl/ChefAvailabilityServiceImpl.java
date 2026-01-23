package com.chefsystem.service.impl;

import com.chefsystem.dto.AvailabilitySlotDto;
import com.chefsystem.entity.*;
import com.chefsystem.admin.entity.Booking;
import com.chefsystem.admin.repository.BookingRepository;
import com.chefsystem.repository.ChefAvailabilitySlotRepository;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.service.ChefAvailabilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChefAvailabilityServiceImpl implements ChefAvailabilityService {

    private final ChefAvailabilitySlotRepository slotRepository;
    private final ChefAccountRepository chefRepository;
    private final BookingRepository bookingRepository;

    @Override
    @Transactional
    public ChefAvailabilitySlot addSlot(Long chefId, AvailabilitySlotDto slotDto) {
        ChefAccount chef = chefRepository.findById(chefId)
                .orElseThrow(() -> new RuntimeException("Chef not found"));

        // Validation: Start < End
        if (!slotDto.getStartTime().isBefore(slotDto.getEndTime())) {
            throw new IllegalArgumentException("Start time must be before end time");
        }

        // Validation: No overlap (4.3.2 - Conflict Prevention at Setup)
        List<ChefAvailabilitySlot> overlaps = slotRepository.findOverlappingSlots(
                chefId, slotDto.getDate(), slotDto.getStartTime(), slotDto.getEndTime());

        if (!overlaps.isEmpty()) {
            throw new IllegalStateException("Time slot overlaps with an existing slot.");
        }

        ChefAvailabilitySlot slot = new ChefAvailabilitySlot();
        slot.setChef(chef);
        slot.setDate(slotDto.getDate());
        slot.setStartTime(slotDto.getStartTime());
        slot.setEndTime(slotDto.getEndTime());
        slot.setBooked(false);

        return slotRepository.save(slot);
    }

    @Override
    @Transactional
    public void deleteSlot(Long slotId) {
        ChefAvailabilitySlot slot = slotRepository.findById(slotId)
                .orElseThrow(() -> new RuntimeException("Slot not found"));
        if (slot.isBooked()) {
            throw new IllegalStateException("Cannot delete a booked slot.");
        }
        slotRepository.delete(slot);
    }

    @Override
    public List<AvailabilitySlotDto> getSlots(Long chefId, LocalDate start, LocalDate end) {
        List<ChefAvailabilitySlot> slots = slotRepository.findByChefIdAndDateBetween(chefId, start, end);
        return slots.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void updateChefStatus(Long chefId, AvailabilityStatus status) {
        // 4.2.1 Manual Status Update
        ChefAccount chef = chefRepository.findById(chefId)
                .orElseThrow(() -> new RuntimeException("Chef not found"));
        chef.setAvailabilityStatus(status);
        chefRepository.save(chef);
        // 4.2.2 Search Result Auto-Update is handled by the data fetch logic reading
        // this status.
    }

    @Override
    @Transactional
    public void blockSlotForBooking(Long bookingId) {
        // 4.3.1 Auto Busy on Booking Acceptance
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // Find the slot that matches this booking
        LocalDate date = booking.getScheduledDate().toLocalDate();
        java.time.LocalTime start = booking.getScheduledDate().toLocalTime();
        java.time.LocalTime end = start.plusHours(booking.getDurationHours());

        // Find overlapping slots to mark as busy
        List<ChefAvailabilitySlot> slots = slotRepository.findOverlappingSlots(
                booking.getChefAccount().getId(), date, start, end);

        if (slots.isEmpty()) {
            // Ideally should match a slot if the booking was based on availability.
            // If not found, we might need to CREATE a busy slot to represent this block.
            // For robustness, let's create a BLOCKING slot.
            ChefAccount chef = booking.getChefAccount();
            ChefAvailabilitySlot blockSlot = new ChefAvailabilitySlot();
            blockSlot.setChef(chef);
            blockSlot.setDate(date);
            blockSlot.setStartTime(start);
            blockSlot.setEndTime(end);
            blockSlot.setBooked(true);
            blockSlot.setBookingId(bookingId);
            slotRepository.save(blockSlot);
        } else {
            // Mark existing interactions as booked
            for (ChefAvailabilitySlot slot : slots) {
                if (slot.isBooked()) {
                    // 4.3.2 Conflict Prevention
                    throw new IllegalStateException("Slot is already booked! Double booking detected.");
                }
                slot.setBooked(true);
                slot.setBookingId(bookingId);
                slotRepository.save(slot);
            }
        }
    }

    private AvailabilitySlotDto mapToDto(ChefAvailabilitySlot slot) {
        AvailabilitySlotDto dto = new AvailabilitySlotDto();
        dto.setId(slot.getId());
        dto.setDate(slot.getDate());
        dto.setStartTime(slot.getStartTime());
        dto.setEndTime(slot.getEndTime());
        dto.setBooked(slot.isBooked());
        return dto;
    }
}
