package com.chefsystem.controller;

import com.chefsystem.dto.AvailabilitySlotDto;
import com.chefsystem.entity.AvailabilityStatus;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.service.ChefAvailabilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chef/availability")
@RequiredArgsConstructor
public class ChefAvailabilityRestController {

    private final ChefAvailabilityService availabilityService;
    private final ChefAccountRepository chefRepository;

    private Long getChefId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserDetails)) {
            throw new RuntimeException("Not authenticated");
        }
        String email = ((UserDetails) authentication.getPrincipal()).getUsername();
        return chefRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found")).getId();
    }

    @GetMapping("/slots")
    public ResponseEntity<List<AvailabilitySlotDto>> getSlots(Authentication auth,
            @RequestParam String start,
            @RequestParam String end) {
        Long chefId = getChefId(auth);
        LocalDate startDate = LocalDate.parse(start);
        LocalDate endDate = LocalDate.parse(end);
        return ResponseEntity.ok(availabilityService.getSlots(chefId, startDate, endDate));
    }

    @PostMapping("/slots")
    public ResponseEntity<?> addSlot(Authentication auth, @RequestBody AvailabilitySlotDto slotDto) {
        Long chefId = getChefId(auth);
        try {
            availabilityService.addSlot(chefId, slotDto);
            return ResponseEntity.ok(Map.of("message", "Slot added successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/slots/{id}")
    public ResponseEntity<?> deleteSlot(@PathVariable Long id) {
        try {
            availabilityService.deleteSlot(id);
            return ResponseEntity.ok(Map.of("message", "Slot removed"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/status")
    public ResponseEntity<?> updateStatus(Authentication auth, @RequestBody Map<String, String> payload) {
        Long chefId = getChefId(auth);
        String statusStr = payload.get("status");
        try {
            AvailabilityStatus status = AvailabilityStatus.valueOf(statusStr);
            availabilityService.updateChefStatus(chefId, status);
            return ResponseEntity.ok(Map.of("message", "Status updated to " + status));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid status"));
        }
    }
}
