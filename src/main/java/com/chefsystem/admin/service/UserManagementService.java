package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.User;
import com.chefsystem.entity.Booking;
import com.chefsystem.admin.entity.Payment;
import com.chefsystem.admin.entity.UserAuditLog;
import com.chefsystem.admin.entity.AccountStatus;
import com.chefsystem.admin.entity.VerificationStatus;
import com.chefsystem.admin.repository.*;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.repository.CustomerRepository;
import com.chefsystem.entity.Customer;
import com.chefsystem.entity.CustomerStatus;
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
    private BookingRepository bookingRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private CustomerRepository customerRepository;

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
        User user = getUserById(userId);
        // Link Admin User to App Customer via Email
        return customerRepository.findByEmail(user.getEmail())
                .map(customer -> bookingRepository.findByCustomerId(customer.getId()))
                .orElse(java.util.Collections.emptyList());
    }

    // FR-4.1.5 View Payment History
    public List<Payment> getUserPayments(Long userId) {
        User user = getUserById(userId);
        return customerRepository.findByEmail(user.getEmail())
                .map(customer -> paymentRepository.findByCustomerId(customer.getId()))
                .orElse(java.util.Collections.emptyList());
    }

    @Autowired
    private com.chefsystem.service.NotificationService notificationService;

    // FR-4.1.6 Suspend User Account
    public void suspendUser(Long userId, String reason) {
        User user = getUserById(userId);
        user.setStatus(AccountStatus.SUSPENDED);
        user.setSuspensionEndDate(LocalDateTime.now().plusDays(30));
        user.setSuspensionReason(reason);
        userRepository.save(user);

        // Sync to Customer Table
        syncCustomerStatus(user.getEmail(), CustomerStatus.SUSPENDED);

        logAction("SUSPEND", user.getEmail(), "Reason: " + reason);

        // Notify Customer
        notificationService.sendNotification(
                user.getEmail(),
                com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                "Account Suspended",
                "Your account has been temporarily suspended. Reason: " + reason,
                "/customer/dashboard" // Assuming dashboard or support page
        );
    }

    // FR-4.1.7 Block User Account
    public void blockUser(Long userId, String reason) {
        User user = getUserById(userId);
        user.setStatus(AccountStatus.BLOCKED);
        user.setSuspensionReason(reason);
        user.setSuspensionEndDate(null); // Permanent
        userRepository.save(user);

        // Sync to Customer Table
        syncCustomerStatus(user.getEmail(), CustomerStatus.BANNED);

        logAction("BLOCK", user.getEmail(), "Reason: " + reason);

        // Notify Customer
        notificationService.sendNotification(
                user.getEmail(),
                com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                "Account Blocked",
                "Your account has been permanently blocked due to violations. Reason: " + reason,
                "/customer/dashboard");
    }

    // FR-4.1.8 Reactivate User Account
    public void reactivateUser(Long userId) {
        User user = getUserById(userId);
        user.setStatus(AccountStatus.ACTIVE);
        user.setSuspensionReason(null);
        user.setSuspensionEndDate(null);
        userRepository.save(user);

        // Sync to Customer Table
        syncCustomerStatus(user.getEmail(), CustomerStatus.ACTIVE);

        logAction("REACTIVATE", user.getEmail(), "Account reactivated manually.");

        // Notify Customer
        notificationService.sendNotification(
                user.getEmail(),
                com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                "Account Reactivated",
                "Your account has been reactivated. You can now log in and book chefs.",
                "/customer/dashboard");
    }

    // FR-4.1.9 Manual Account Verification
    public void verifyUserManual(Long userId) {
        User user = getUserById(userId);
        user.setVerificationStatus(VerificationStatus.VERIFIED);
        userRepository.save(user);

        logAction("VERIFY_MANUAL", user.getEmail(), "Manual verification by admin.");

        // Notify Customer
        notificationService.sendNotification(
                user.getEmail(),
                com.chefsystem.entity.NotificationType.VERIFICATION_UPDATE,
                "Account Verified",
                "Your account identity has been verified by our administration.",
                "/customer/dashboard");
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

    private void syncCustomerStatus(String email, CustomerStatus status) {
        try {
            List<Customer> customers = customerRepository.findAllByEmail(email);
            for (Customer c : customers) {
                c.setStatus(status);
                customerRepository.save(c);
            }
        } catch (Exception e) {
            System.err.println("Failed to sync customer status: " + e.getMessage());
        }
    }
}
