package com.chefsystem.service;

import com.chefsystem.dto.AvailabilitySlotDto;
import com.chefsystem.entity.AvailabilityStatus;
import com.chefsystem.entity.ChefAvailabilitySlot;

import java.time.LocalDate;
import java.util.List;

public interface ChefAvailabilityService {

    // 4.1.1 & 4.1.2: Add/Manage slots
    ChefAvailabilitySlot addSlot(Long chefId, AvailabilitySlotDto slotDto);

    void deleteSlot(Long slotId);

    List<AvailabilitySlotDto> getSlots(Long chefId, LocalDate start, LocalDate end);

    // 4.2.1: Manual Status Update
    void updateChefStatus(Long chefId, AvailabilityStatus status);

    // 4.3.1: Auto Busy logic
    void blockSlotForBooking(Long bookingId);
}
