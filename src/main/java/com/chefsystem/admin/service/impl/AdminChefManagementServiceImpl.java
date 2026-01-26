package com.chefsystem.admin.service.impl;

import com.chefsystem.admin.entity.AdminAuditLog;
import com.chefsystem.admin.entity.CommissionSetting;
import com.chefsystem.admin.repository.AdminAuditLogRepository;
import com.chefsystem.admin.repository.CommissionSettingRepository;
import com.chefsystem.admin.service.AdminChefManagementService;
import com.chefsystem.admin.entity.AccountStatus;
import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefStatus;
import com.chefsystem.entity.NotificationType;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminChefManagementServiceImpl implements AdminChefManagementService {

        private final ChefAccountRepository chefAccountRepository;
        private final AdminAuditLogRepository auditLogRepository;
        private final CommissionSettingRepository commissionSettingRepository;
        private final com.chefsystem.admin.repository.ChefRepository adminChefRepository;
        private final UserRepository userRepository;

        @Autowired(required = false)
        private NotificationService chefNotificationService;

        @Override
        @Transactional
        public void approveChef(Long chefId, String adminEmail, String reason) {
                ChefAccount chef = getChefById(chefId);

                chef.setAccountStatus(ChefStatus.APPROVED);
                chef.setUpdatedAt(LocalDateTime.now());
                chefAccountRepository.save(chef);

                // Sync to User & Admin Chef
                userRepository.findByEmail(chef.getEmail()).ifPresent(user -> {
                        user.setEnabled(true);
                        user.setAccountLocked(false);
                        user.setStatus(AccountStatus.ACTIVE);
                        userRepository.save(user);

                        com.chefsystem.admin.entity.Chef adminChef = adminChefRepository.findByUserId(user.getId());
                        if (adminChef != null) {
                                adminChef.setStatus(com.chefsystem.admin.entity.ChefStatus.APPROVED);
                                adminChefRepository.save(adminChef);
                        }
                });

                logAdminAction(adminEmail, "APPROVE_CHEF", "CHEF", chefId,
                                "Approved chef: " + chef.getFullName(), reason);

                // Send notification to chef
                sendChefNotification(chef.getEmail(), NotificationType.VERIFICATION_UPDATE,
                                "Profile Approved",
                                "Congratulations! Your chef profile has been approved. You can now start receiving bookings.",
                                "/chef/dashboard");
        }

        @Override
        @Transactional
        public void rejectChef(Long chefId, String adminEmail, String reason) {
                ChefAccount chef = getChefById(chefId);

                chef.setAccountStatus(ChefStatus.REJECTED);
                chef.setUpdatedAt(LocalDateTime.now());
                chefAccountRepository.save(chef);

                // Sync to User & Admin Chef
                userRepository.findByEmail(chef.getEmail()).ifPresent(user -> {
                        user.setEnabled(false);
                        user.setStatus(AccountStatus.SUSPENDED);
                        userRepository.save(user);

                        com.chefsystem.admin.entity.Chef adminChef = adminChefRepository.findByUserId(user.getId());
                        if (adminChef != null) {
                                adminChef.setStatus(com.chefsystem.admin.entity.ChefStatus.REJECTED);
                                adminChef.setRejectionReason(reason);
                                adminChefRepository.save(adminChef);
                        }
                });

                logAdminAction(adminEmail, "REJECT_CHEF", "CHEF", chefId,
                                "Rejected chef: " + chef.getFullName(), reason);

                // Send notification to chef
                sendChefNotification(chef.getEmail(), NotificationType.VERIFICATION_UPDATE,
                                "Profile Rejected", "Your chef profile application has been rejected. Reason: "
                                                + (reason != null ? reason : "Not specified"),
                                "/chef/profile");
        }

        @Override
        @Transactional
        public void verifyChefId(Long chefId, String adminEmail, boolean approved, String reason) {
                ChefAccount chef = getChefById(chefId);

                if (approved) {
                        chef.setAccountStatus(ChefStatus.PENDING_APPROVAL);
                        logAdminAction(adminEmail, "VERIFY_CHEF_ID", "CHEF", chefId,
                                        "ID verified for chef: " + chef.getFullName(), reason);

                        // Send notification to chef
                        sendChefNotification(chef.getEmail(), NotificationType.VERIFICATION_UPDATE,
                                        "ID Verified",
                                        "Your identity documents have been verified. Your profile is now pending final approval.",
                                        "/chef/dashboard");
                } else {
                        chef.setAccountStatus(ChefStatus.PROFILE_COMPLETED);
                        logAdminAction(adminEmail, "REJECT_CHEF_ID", "CHEF", chefId,
                                        "ID rejected for chef: " + chef.getFullName(), reason);

                        // Send notification to chef
                        sendChefNotification(chef.getEmail(), NotificationType.VERIFICATION_UPDATE,
                                        "ID Verification Failed",
                                        "Your identity documents could not be verified. Reason: "
                                                        + (reason != null ? reason
                                                                        : "Please re-upload clear documents"),
                                        "/chef/profile");
                }

                chef.setUpdatedAt(LocalDateTime.now());
                chefAccountRepository.save(chef);
        }

        @Override
        @Transactional
        public void updateCommission(BigDecimal percentage, String adminEmail, String description) {
                // Deactivate old settings
                commissionSettingRepository.findAll().forEach(setting -> {
                        setting.setActive(false);
                        commissionSettingRepository.save(setting);
                });

                // Create new setting
                CommissionSetting newSetting = new CommissionSetting();
                newSetting.setCommissionPercentage(percentage);
                newSetting.setDescription(description);
                newSetting.setUpdatedBy(adminEmail);
                newSetting.setEffectiveFrom(LocalDateTime.now());
                newSetting.setActive(true);
                commissionSettingRepository.save(newSetting);

                logAdminAction(adminEmail, "UPDATE_COMMISSION", "SYSTEM", null,
                                "Updated commission to: " + percentage + "%", description);
        }

        @Override
        public BigDecimal getCurrentCommission() {
                return commissionSettingRepository.findActiveCommission()
                                .map(CommissionSetting::getCommissionPercentage)
                                .orElse(new BigDecimal("15.00")); // Default 15%
        }

        @Override
        public Map<String, Object> getChefEarnings(Long chefId) {
                ChefAccount chef = getChefById(chefId);
                Map<String, Object> earnings = new HashMap<>();

                earnings.put("chefId", chef.getId());
                earnings.put("chefName", chef.getFullName());
                earnings.put("email", chef.getEmail());
                earnings.put("totalEarnings", BigDecimal.ZERO); // TODO: Calculate from bookings
                earnings.put("pendingPayouts", BigDecimal.ZERO);
                earnings.put("completedPayouts", BigDecimal.ZERO);
                earnings.put("commission", getCurrentCommission());

                return earnings;
        }

        @Override
        public Page<Map<String, Object>> getAllChefEarnings(Pageable pageable) {
                return chefAccountRepository.findByAccountStatus(ChefStatus.APPROVED, pageable)
                                .map(chef -> getChefEarnings(chef.getId()));
        }

        @Override
        public Map<String, Object> getChefPayoutStatus(Long chefId) {
                ChefAccount chef = getChefById(chefId);
                Map<String, Object> status = new HashMap<>();

                status.put("chefId", chef.getId());
                status.put("chefName", chef.getFullName());
                status.put("pendingAmount", BigDecimal.ZERO);
                status.put("lastPayoutDate", null);
                status.put("nextPayoutDate", null);
                status.put("totalPaid", BigDecimal.ZERO);

                return status;
        }

        @Override
        public Page<Map<String, Object>> getAllPayoutStatuses(Pageable pageable) {
                return chefAccountRepository.findByAccountStatus(ChefStatus.APPROVED, pageable)
                                .map(chef -> getChefPayoutStatus(chef.getId()));
        }

        @Override
        @Transactional
        public void suspendChef(Long chefId, String adminEmail, String reason) {
                ChefAccount chef = getChefById(chefId);

                chef.setAccountStatus(ChefStatus.SUSPENDED);
                chef.setUpdatedAt(LocalDateTime.now());
                chefAccountRepository.save(chef);

                // Sync to User & Admin Chef
                userRepository.findByEmail(chef.getEmail()).ifPresent(user -> {
                        user.setStatus(AccountStatus.SUSPENDED);
                        user.setAccountLocked(true);
                        userRepository.save(user);

                        com.chefsystem.admin.entity.Chef adminChef = adminChefRepository.findByUserId(user.getId());
                        if (adminChef != null) {
                                adminChef.setStatus(com.chefsystem.admin.entity.ChefStatus.SUSPENDED);
                                adminChef.setSuspensionReason(reason);
                                adminChefRepository.save(adminChef);
                        }
                });

                logAdminAction(adminEmail, "SUSPEND_CHEF", "CHEF", chefId,
                                "Suspended chef: " + chef.getFullName(), reason);

                // Send notification to chef
                sendChefNotification(chef.getEmail(), NotificationType.SYSTEM_ALERT,
                                "Account Suspended", "Your chef account has been temporarily suspended. Reason: "
                                                + (reason != null ? reason : "Policy violation"),
                                "/chef/suspended");
        }

        @Override
        @Transactional
        public void banChef(Long chefId, String adminEmail, String reason) {
                ChefAccount chef = getChefById(chefId);

                chef.setAccountStatus(ChefStatus.BANNED);
                chef.setUpdatedAt(LocalDateTime.now());
                chefAccountRepository.save(chef);

                // Sync to User & Admin Chef
                userRepository.findByEmail(chef.getEmail()).ifPresent(user -> {
                        user.setEnabled(false);
                        user.setAccountLocked(true);
                        user.setStatus(AccountStatus.BLOCKED);
                        userRepository.save(user);

                        com.chefsystem.admin.entity.Chef adminChef = adminChefRepository.findByUserId(user.getId());
                        if (adminChef != null) {
                                adminChef.setStatus(com.chefsystem.admin.entity.ChefStatus.PERMANENTLY_SUSPENDED);
                                adminChef.setSuspensionReason(reason);
                                adminChefRepository.save(adminChef);
                        }
                });

                logAdminAction(adminEmail, "BAN_CHEF", "CHEF", chefId,
                                "Banned chef: " + chef.getFullName(), reason);

                // Send notification to chef
                sendChefNotification(chef.getEmail(), NotificationType.SYSTEM_ALERT,
                                "Account Banned", "Your chef account has been permanently banned. Reason: "
                                                + (reason != null ? reason : "Serious policy violation"),
                                "/chef/suspended");
        }

        @Override
        @Transactional
        public void logAdminAction(String adminEmail, String action, String targetType, Long targetId, String details,
                        String reason) {
                AdminAuditLog log = new AdminAuditLog();
                log.setAdminEmail(adminEmail);
                log.setAction(action);
                log.setTargetType(targetType);
                log.setTargetId(targetId);
                log.setDetails(details);
                log.setReason(reason);
                log.setTimestamp(LocalDateTime.now());

                auditLogRepository.save(log);
        }

        @Override
        @Transactional
        public void activateChef(Long chefId, String adminEmail) {
                ChefAccount chef = getChefById(chefId);
                chef.setAccountStatus(ChefStatus.APPROVED);
                chef.setUpdatedAt(LocalDateTime.now());
                chefAccountRepository.save(chef);

                // Sync to User & Admin Chef
                userRepository.findByEmail(chef.getEmail()).ifPresent(user -> {
                        user.setEnabled(true);
                        user.setAccountLocked(false);
                        user.setStatus(AccountStatus.ACTIVE);
                        userRepository.save(user);

                        com.chefsystem.admin.entity.Chef adminChef = adminChefRepository.findByUserId(user.getId());
                        if (adminChef != null) {
                                adminChef.setStatus(com.chefsystem.admin.entity.ChefStatus.APPROVED);
                                adminChef.setSuspensionEndDate(null);
                                adminChef.setSuspensionReason(null);
                                adminChefRepository.save(adminChef);
                        }
                });

                logAdminAction(adminEmail, "ACTIVATE_CHEF", "CHEF", chefId,
                                "Activated chef: " + chef.getFullName(), null);

                sendChefNotification(chef.getEmail(), NotificationType.SYSTEM_ALERT,
                                "Account Reactivated",
                                "Your chef account has been reactivated. You can now take bookings again.",
                                "/chef/dashboard");
        }

        @Override
        @Transactional
        public void deactivateChef(Long chefId, String adminEmail, String reason) {
                ChefAccount chef = getChefById(chefId);
                // We use SUSPENDED for deactivation as well in this context
                chef.setAccountStatus(ChefStatus.SUSPENDED);
                chef.setUpdatedAt(LocalDateTime.now());
                chefAccountRepository.save(chef);

                logAdminAction(adminEmail, "DEACTIVATE_CHEF", "CHEF", chefId,
                                "Deactivated chef: " + chef.getFullName(), reason);

                sendChefNotification(chef.getEmail(), NotificationType.SYSTEM_ALERT,
                                "Account Deactivated",
                                "Your chef account has been deactivated. Reason: "
                                                + (reason != null ? reason : "Not specified"),
                                "/chef/dashboard");
        }

        @Override
        @Transactional
        public void requestChanges(Long chefId, String adminEmail, String comments) {
                ChefAccount chef = getChefById(chefId);
                // Map to PROFILE_COMPLETED or similar to allow them to edit
                chef.setAccountStatus(ChefStatus.PROFILE_COMPLETED);
                chef.setUpdatedAt(LocalDateTime.now());
                chefAccountRepository.save(chef);

                logAdminAction(adminEmail, "REQUEST_CHANGES", "CHEF", chefId,
                                "Requested changes from chef: " + chef.getFullName(), comments);

                sendChefNotification(chef.getEmail(), NotificationType.VERIFICATION_UPDATE,
                                "Changes Requested",
                                "An admin has requested changes to your profile. Comments: " + comments,
                                "/chef/profile");
        }

        @Override
        public List<Map<String, Object>> getAuditLogs(int limit) {
                return auditLogRepository.findTop50ByOrderByTimestampDesc().stream()
                                .limit(limit)
                                .map(log -> {
                                        Map<String, Object> map = new HashMap<>();
                                        map.put("id", log.getId());
                                        map.put("adminEmail", log.getAdminEmail());
                                        map.put("action", log.getAction());
                                        map.put("targetType", log.getTargetType());
                                        map.put("targetId", log.getTargetId());
                                        map.put("details", log.getDetails());
                                        map.put("reason", log.getReason());
                                        map.put("timestamp", log.getTimestamp());
                                        return map;
                                })
                                .collect(Collectors.toList());
        }

        @Override
        public Page<ChefAccount> getPendingChefs(Pageable pageable) {
                return chefAccountRepository.findByAccountStatus(ChefStatus.PENDING_APPROVAL, pageable);
        }

        @Override
        public ChefAccount getChefById(Long id) {
                // First try to find by ID in ChefAccountRepository (in case it is actually a
                // ChefAccount ID)
                Optional<ChefAccount> account = chefAccountRepository.findById(id);
                if (account.isPresent()) {
                        return account.get();
                }

                // If not found, try to find by ID in AdminChefRepository, get email, and find
                // by email in ChefAccountRepository
                return adminChefRepository.findById(id)
                                .map(adminChef -> chefAccountRepository.findByEmail(adminChef.getUser().getEmail())
                                                .orElseThrow(() -> new RuntimeException(
                                                                "ChefAccount not found for email: "
                                                                                + adminChef.getUser().getEmail())))
                                .orElseThrow(() -> new RuntimeException("Chef not found with ID: " + id));
        }

        // Helper method to send notifications to chefs
        private void sendChefNotification(String email, NotificationType type, String title, String message,
                        String actionUrl) {
                if (chefNotificationService != null) {
                        try {
                                chefNotificationService.sendNotification(email, type, title, message, actionUrl);
                        } catch (Exception e) {
                                // Notification failed - log but don't break the flow
                        }
                }
        }
}
