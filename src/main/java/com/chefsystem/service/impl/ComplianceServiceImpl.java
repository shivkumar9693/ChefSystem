package com.chefsystem.service.impl;

import com.chefsystem.admin.repository.PaymentRepository;
import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.dto.DataAccessRequestDTO;
import com.chefsystem.admin.entity.Payment;
import com.chefsystem.admin.entity.User;
import com.chefsystem.entity.*;
import com.chefsystem.repository.*;
import com.chefsystem.service.ComplianceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ComplianceServiceImpl implements ComplianceService {

    private final DataAccessRequestRepository dataAccessRequestRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final ChefReviewRepository chefReviewRepository;
    private final CustomerRepository customerRepository;
    private final ChefAccountRepository chefAccountRepository;
    private final com.chefsystem.admin.repository.ChefRepository adminChefRepository;
    private final com.chefsystem.service.MailService mailService;

    @Override
    @Transactional
    public DataAccessRequest submitDataAccessRequest(User user, DataAccessRequestDTO requestDTO) {
        // Check for pending requests of same type
        List<DataAccessRequest.RequestStatus> pendingStatuses = Arrays.asList(
                DataAccessRequest.RequestStatus.PENDING,
                DataAccessRequest.RequestStatus.IN_PROGRESS);

        DataAccessRequest.RequestType requestType = DataAccessRequest.RequestType.valueOf(
                requestDTO.getRequestType().toUpperCase());

        boolean hasPending = dataAccessRequestRepository.existsByUserAndRequestTypeAndStatusIn(
                user, requestType, pendingStatuses);

        if (hasPending) {
            throw new RuntimeException("You already have a pending " + requestType + " request");
        }

        // Create new request
        DataAccessRequest request = new DataAccessRequest();
        request.setUser(user);
        request.setRequestType(requestType);
        request.setRequestDetails(requestDTO.getRequestDetails());
        request.setStatus(DataAccessRequest.RequestStatus.PENDING);

        return dataAccessRequestRepository.save(request);
    }

    @Override
    public List<DataAccessRequest> getUserRequests(User user) {
        return dataAccessRequestRepository.findByUserOrderByRequestedAtDesc(user);
    }

    @Override
    public Map<String, Object> exportUserData(User user) {
        Map<String, Object> userData = new HashMap<>();

        // Personal Information
        Map<String, Object> personalInfo = new HashMap<>();
        personalInfo.put("email", user.getEmail());
        personalInfo.put("fullName", user.getFullName()); // User entity uses getFullName, not firstName/lastName
        personalInfo.put("phoneNumber", user.getPhoneNumber());
        personalInfo.put("role", user.getRole().name());
        personalInfo.put("createdAt", user.getCreatedAt());
        personalInfo.put("twoFactorEnabled", user.getTwoFactorEnabled());
        userData.put("personalInfo", personalInfo);

        // Try to find Customer profile
        Optional<Customer> customerOpt = customerRepository.findByEmail(user.getEmail());
        if (customerOpt.isPresent()) {
            Customer customer = customerOpt.get();
            Map<String, Object> customerData = new HashMap<>();
            customerData.put("address", customer.getCurrentAddress());
            customerData.put("city", customer.getCity());
            // Customer entity in this project might not have state/zipCode structure
            // exactly as expected
            // mapping closest available fields
            customerData.put("country", customer.getCountry());
            userData.put("customerProfile", customerData);

            // Bookings
            List<Booking> bookings = bookingRepository.findByCustomerId(customer.getId());
            userData.put("bookings", bookings);

            // Reviews
            List<ChefReview> reviews = chefReviewRepository.findByCustomerId(customer.getId());
            userData.put("reviews", reviews);

            // Payment history (linked to customer, not directly to User)
            List<Payment> payments = paymentRepository.findByCustomerId(customer.getId());
            userData.put("payments", payments);
        }

        // Try to find Chef profile
        Optional<ChefAccount> chefOpt = chefAccountRepository.findByEmail(user.getEmail());
        if (chefOpt.isPresent()) {
            ChefAccount chef = chefOpt.get();
            Map<String, Object> chefData = new HashMap<>();
            chefData.put("specialties", chef.getSpecialties());
            chefData.put("experience", chef.getExperienceYears());
            chefData.put("bio", chef.getBio());
            chefData.put("hourlyRate", chef.getHourlyRate());
            // Rating is likely calculated, skipping for basic data export
            chefData.put("availabilityStatus", chef.getAvailabilityStatus());
            userData.put("chefProfile", chefData);
        }

        // Consent preferences
        Map<String, Object> consent = new HashMap<>();
        consent.put("dataProcessingConsent", user.getDataProcessingConsent());
        consent.put("marketingConsent", user.getMarketingConsent());
        userData.put("consentPreferences", consent);

        return userData;
    }

    @Override
    @Transactional
    public void processAccountDeletion(User user) {
        // This is a soft delete - mark user as deleted
        // Actual data deletion should be handled by admin after verification

        // Check for active bookings if user is a customer
        Optional<Customer> customerOpt = customerRepository.findByEmail(user.getEmail());
        if (customerOpt.isPresent()) {
            List<Booking> activeBookings = bookingRepository
                    .findByCustomer_IdAndStatusInOrderByBookingDateAscStartTimeAsc(
                            customerOpt.get().getId(),
                            Arrays.asList(BookingStatus.PENDING, BookingStatus.ACCEPTED, BookingStatus.IN_PROGRESS));

            if (!activeBookings.isEmpty()) {
                throw new RuntimeException(
                        "Cannot delete account with active bookings. Please cancel or complete them first.");
            }
        }

        // Create deletion request
        DataAccessRequest deletionRequest = new DataAccessRequest();
        deletionRequest.setUser(user);
        deletionRequest.setRequestType(DataAccessRequest.RequestType.DELETION);
        deletionRequest.setRequestDetails("User requested account deletion");
        deletionRequest.setStatus(DataAccessRequest.RequestStatus.PENDING);

        dataAccessRequestRepository.save(deletionRequest);

        // Lock account immediately
        user.setAccountLocked(true);
        userRepository.save(user);

        // Also lock Chef profile if applicable (Sync across all layers)
        chefAccountRepository.findByEmail(user.getEmail()).ifPresent(chef -> {
            chef.setAccountStatus(ChefStatus.SUSPENDED);
            chefAccountRepository.save(chef);

            // Update Admin-side Chef Status as well
            com.chefsystem.admin.entity.Chef adminChef = adminChefRepository.findByUserId(user.getId());
            if (adminChef != null) {
                adminChef.setStatus(com.chefsystem.admin.entity.ChefStatus.SUSPENDED);
                adminChefRepository.save(adminChef);
            }
        });
    }

    @Override
    @Transactional
    public void updateConsentPreferences(User user, boolean dataProcessing, boolean marketing) {
        user.setDataProcessingConsent(dataProcessing);
        user.setMarketingConsent(marketing);
        userRepository.save(user);
    }

    @Override
    public boolean hasPendingDeletionRequest(User user) {
        return dataAccessRequestRepository.existsByUserAndRequestTypeAndStatusIn(
                user,
                DataAccessRequest.RequestType.DELETION,
                Arrays.asList(
                        DataAccessRequest.RequestStatus.PENDING,
                        DataAccessRequest.RequestStatus.IN_PROGRESS));
    }

    @Override
    public List<DataAccessRequest> getAllRequests() {
        return dataAccessRequestRepository.findAllByOrderByRequestedAtDesc();
    }

    @Override
    @Transactional
    public DataAccessRequest updateRequestStatus(Long requestId, DataAccessRequest.RequestStatus status,
            String responseDetails, User admin) {
        DataAccessRequest request = getRequestById(requestId);
        DataAccessRequest.RequestStatus oldStatus = request.getStatus();
        request.setStatus(status);
        request.setResponseDetails(responseDetails);
        request.setProcessedAt(LocalDateTime.now());
        request.setProcessedBy(admin);

        // Send Notification Email if status changed
        if (oldStatus != status) {
            String subject = "ChefSystem - Compliance Request Update (#" + requestId + ")";
            String title = "Request Update: " + request.getRequestType();

            String statusColor = (status == DataAccessRequest.RequestStatus.COMPLETED) ? "#16a34a"
                    : (status == DataAccessRequest.RequestStatus.REJECTED) ? "#dc2626" : "#4f46e5";

            String formattedMessage = String.format(
                    "Hello %s,<br><br>There has been an update to your data compliance request.<br><br>" +
                            "<b>Request Type:</b> %s<br>" +
                            "<b>New Status:</b> <span style='color: %s; font-weight: bold;'>%s</span><br><br>" +
                            "<b>Admin Comments:</b><br><div style='background: #f8fafc; padding: 15px; border-radius: 8px; border: 1px solid #e2e8f0;'>%s</div><br>"
                            +
                            "If you have any further questions, please contact our support team.",
                    request.getUser().getFullName(),
                    request.getRequestType(),
                    statusColor,
                    status,
                    responseDetails);

            String actionUrl = (request.getUser().getRole() == com.chefsystem.admin.entity.User.Role.CHEF)
                    ? "/chef/security"
                    : "/customer/security";

            String htmlBody = com.chefsystem.util.EmailTemplates.getNotificationTemplate(
                    title,
                    formattedMessage,
                    "View Security Settings",
                    actionUrl);

            try {
                mailService.sendHtml(request.getUser().getEmail(), subject, htmlBody);
            } catch (Exception e) {
                System.err.println("Failed to send compliance update email: " + e.getMessage());
            }
        }

        // Handle Permanent Deletion Cleanup
        if (status == DataAccessRequest.RequestStatus.COMPLETED
                && request.getRequestType() == DataAccessRequest.RequestType.DELETION) {
            User targetUser = request.getUser();

            // 1. Lock Main User
            targetUser.setEnabled(false);
            targetUser.setAccountLocked(true);
            targetUser.setStatus(com.chefsystem.admin.entity.AccountStatus.BLOCKED);
            userRepository.save(targetUser);

            // 2. Lock Chef Profiles
            chefAccountRepository.findByEmail(targetUser.getEmail()).ifPresent(chef -> {
                chef.setAccountStatus(ChefStatus.BANNED);
                chefAccountRepository.save(chef);

                com.chefsystem.admin.entity.Chef adminChef = adminChefRepository.findByUserId(targetUser.getId());
                if (adminChef != null) {
                    adminChef.setStatus(com.chefsystem.admin.entity.ChefStatus.PERMANENTLY_SUSPENDED);
                    adminChefRepository.save(adminChef);
                }
            });

            // 3. Lock Customer Profiles
            customerRepository.findByEmail(targetUser.getEmail()).ifPresent(customer -> {
                customer.setStatus(CustomerStatus.BANNED);
                customerRepository.save(customer);
            });
        }

        return dataAccessRequestRepository.save(request);
    }

    @Override
    public DataAccessRequest getRequestById(Long id) {
        return dataAccessRequestRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Request not found"));
    }
}
