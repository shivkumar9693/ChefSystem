package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.User;
import com.chefsystem.admin.entity.Booking;
import com.chefsystem.admin.entity.Payment;
import com.chefsystem.admin.entity.UserAuditLog;
import com.chefsystem.admin.entity.AccountStatus;
import com.chefsystem.admin.entity.VerificationStatus;
import com.chefsystem.admin.repository.*;
import com.chefsystem.exception.NotFoundException;
import com.chefsystem.security.AdminUserDetails;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class UserManagementService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserBookingRepository userBookingRepository; // Specialized or reuse BookingRepository

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private UserAuditLogRepository auditLogRepository;

    // FR-4.1.1 View All Users
    public List<User> getAllCustomers() {
        return userRepository.findAllCustomers();
    }

    // FR-4.1.2 Search Users
    public List<User> searchUsers(String query) {
        if (query == null || query.trim().isEmpty()) {
            return getAllCustomers();
        }
        return userRepository.searchCustomers(query);
    }

    // Common: Get User by ID
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .filter(u -> u.getRole() == User.Role.CUSTOMER)
                .orElseThrow(() -> new NotFoundException("User not found with id: " + id));
    }

    // FR-4.1.4 View Known Booking History
    public List<Booking> getUserBookings(Long userId) {
        return userBookingRepository.findByCustomerIdOrderByCreatedAtDesc(userId);
    }

    // FR-4.1.5 View Payment History
    public List<Payment> getUserPayments(Long userId) {
        return paymentRepository.findByCustomerId(userId);
    }

    // FR-4.1.6 Suspend User Account
    public void suspendUser(Long userId, String reason) {
        User user = getUserById(userId);
        user.setStatus(AccountStatus.SUSPENDED);
        // Default suspension often has a reviewing period, let's say 30 days or
        // indefinite until manual review
        // Detailed implementation would allow setting date via UI, simplifying here to
        // Indefinite/Review Required
        user.setSuspensionEndDate(LocalDateTime.now().plusDays(30));
        user.setSuspensionReason(reason);
        userRepository.save(user);

        logAction("SUSPEND", user.getEmail(), "Reason: " + reason);
    }

    // FR-4.1.7 Block User Account
    public void blockUser(Long userId, String reason) {
        User user = getUserById(userId);
        user.setStatus(AccountStatus.BLOCKED);
        user.setSuspensionReason(reason);
        user.setSuspensionEndDate(null); // Permanent
        userRepository.save(user);

        logAction("BLOCK", user.getEmail(), "Reason: " + reason);
    }

    // FR-4.1.8 Reactivate User Account
    public void reactivateUser(Long userId) {
        User user = getUserById(userId);
        user.setStatus(AccountStatus.ACTIVE);
        user.setSuspensionReason(null);
        user.setSuspensionEndDate(null);
        userRepository.save(user);

        logAction("REACTIVATE", user.getEmail(), "Account reactivated manually.");
    }

    // FR-4.1.9 Manual Account Verification
    public void verifyUserManual(Long userId) {
        User user = getUserById(userId);
        user.setVerificationStatus(VerificationStatus.VERIFIED);
        userRepository.save(user);

        logAction("VERIFY_MANUAL", user.getEmail(), "Manual verification by admin.");
    }

    // FR-4.1.11 Audit User Actions (Get Logs)
    public List<UserAuditLog> getUserAuditLogs(Long userId) {
        User user = getUserById(userId);
        return auditLogRepository.findByTargetUserEmailOrderByCreatedAtDesc(user.getEmail());
    }

    private void logAction(String action, String targetEmail, String details) {
        UserAuditLog log = new UserAuditLog();
        log.setAction(action);
        log.setTargetUserEmail(targetEmail);
        log.setDetails(details);

        // Try to get current admin
        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof AdminUserDetails) {
                log.setPerformedBy(((AdminUserDetails) principal).getAdminUser());
            }
        } catch (Exception e) {
            // Ignore if system action or no context
        }

        auditLogRepository.save(log);
    }
}
