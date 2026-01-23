package com.chefsystem.admin.service;

import com.chefsystem.entity.ChefAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface AdminChefManagementService {

    // FR-10.1.1 Approve Chef Profile
    void approveChef(Long chefId, String adminEmail, String reason);

    // FR-10.1.2 Reject Chef Profile
    void rejectChef(Long chefId, String adminEmail, String reason);

    // FR-10.1.3 ID Verification
    void verifyChefId(Long chefId, String adminEmail, boolean approved, String reason);

    // FR-10.1.4 Commission Setup
    void updateCommission(BigDecimal percentage, String adminEmail, String description);

    BigDecimal getCurrentCommission();

    // FR-10.1.5 View Chef Earnings
    Map<String, Object> getChefEarnings(Long chefId);

    Page<Map<String, Object>> getAllChefEarnings(Pageable pageable);

    // FR-10.1.6 Payout Status Tracking
    Map<String, Object> getChefPayoutStatus(Long chefId);

    Page<Map<String, Object>> getAllPayoutStatuses(Pageable pageable);

    // FR-10.1.7 Suspend Chef Account
    void suspendChef(Long chefId, String adminEmail, String reason);

    // FR-10.1.8 Ban Chef Account
    void banChef(Long chefId, String adminEmail, String reason);

    // FR-10.1.9 Audit Actions
    void logAdminAction(String adminEmail, String action, String targetType, Long targetId, String details,
            String reason);

    List<Map<String, Object>> getAuditLogs(int limit);

    // Additional Profile Actions
    void activateChef(Long chefId, String adminEmail);

    void deactivateChef(Long chefId, String adminEmail, String reason);

    void requestChanges(Long chefId, String adminEmail, String comments);

    // Helper methods
    Page<ChefAccount> getPendingChefs(Pageable pageable);

    ChefAccount getChefById(Long id);
}
