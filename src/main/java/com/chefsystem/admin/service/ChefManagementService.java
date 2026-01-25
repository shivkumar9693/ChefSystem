package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.*;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.admin.repository.ChefRepository;
import com.chefsystem.admin.repository.ComplaintRepository;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.exception.NotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.math.BigDecimal;

@Service
@Transactional
public class ChefManagementService {

    @Autowired
    private ChefRepository chefRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ComplaintRepository complaintRepository;

    @Autowired
    private com.chefsystem.service.NotificationService notificationService;

    // --- FR-3.1.1 View Chef Applications ---
    public List<Chef> getPendingApplications() {
        return chefRepository.findByStatus(ChefStatus.PENDING);
    }

    // --- FR-3.2.1 View All Chefs ---
    public List<Chef> getAllChefs() {
        return chefRepository.findAll();
    }

    // --- FR-3.1.2 View Personal Details & FR-3.1.3 Skills & FR-3.1.4 Documents ---
    // Also used for FR-3.2.7 View Performance Metrics
    public Chef getChefById(Long id) {
        return chefRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Chef not found with id: " + id));
    }

    // --- FR-3.1.5 Approve Chef ---
    public void approveChef(Long id) {
        Chef chef = getChefById(id);
        chef.setStatus(ChefStatus.APPROVED);
        // Assuming "Active" means Approved and enabled.
        // User enabled status is separate, but implies check.
        chef.getUser().setEnabled(true);
        chefRepository.save(chef);

        // Notify
        notificationService.sendNotification(
                chef.getUser().getEmail(),
                com.chefsystem.entity.NotificationType.VERIFICATION_UPDATE,
                "Congratulations! Profile Approved",
                "We are thrilled to inform you that your chef profile has been verified and approved. You can now start accepting bookings!",
                "/chef/dashboard");
    }

    // --- FR-3.1.6 Reject Chef ---
    public void rejectChef(Long id, String reason) {
        Chef chef = getChefById(id);
        chef.setStatus(ChefStatus.REJECTED);
        chef.setRejectionReason(reason);
        chefRepository.save(chef);

        // Notify
        notificationService.sendNotification(
                chef.getUser().getEmail(),
                com.chefsystem.entity.NotificationType.VERIFICATION_UPDATE,
                "Application Status Update",
                "Thank you for your interest. Unfortunately, your application was not approved at this time. Reason: "
                        + reason,
                "/chef/dashboard");
    }

    // --- FR-3.1.7 Request Profile Changes ---
    public void requestChanges(Long id, String comments) {
        Chef chef = getChefById(id);
        chef.setStatus(ChefStatus.CHANGES_REQUESTED);
        // We can append comments to rejectionReason or a separate field.
        // Using rejectionReason just to store the last admin feedback.
        chef.setRejectionReason(comments);
        chefRepository.save(chef);

        // Notify
        notificationService.sendNotification(
                chef.getUser().getEmail(),
                com.chefsystem.entity.NotificationType.VERIFICATION_UPDATE,
                "Action Required: Profile Update",
                "We need a few changes to your profile before approval. Comments: " + comments,
                "/chef/profile");
    }

    // --- FR-3.2.2 Edit Chef Details ---
    public void updateChefProfile(Long id, Chef updatedDetails) {
        Chef chef = getChefById(id);
        chef.setSpecialty(updatedDetails.getSpecialty());
        chef.setLocation(updatedDetails.getLocation());
        chef.setExperienceYears(updatedDetails.getExperienceYears());
        chef.setSkills(updatedDetails.getSkills());
        chef.setBio(updatedDetails.getBio());
        // Do not update status here usually
        chefRepository.save(chef);
    }

    // --- FR-3.2.3 Activate Chef ---
    public void activateChef(Long id) {
        Chef chef = getChefById(id);
        if (chef.getStatus() == ChefStatus.APPROVED || chef.getStatus() == ChefStatus.INACTIVE
                || chef.getStatus() == ChefStatus.SUSPENDED || chef.getStatus() == ChefStatus.PERMANENTLY_SUSPENDED) {
            chef.setStatus(ChefStatus.APPROVED);
            chef.setSuspensionEndDate(null);
            chef.setSuspensionReason(null);
            chefRepository.save(chef);

            // Notify
            notificationService.sendNotification(
                    chef.getUser().getEmail(),
                    com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                    "Account Reactivated",
                    "Your account has been reactivated. You have full access to the platform again.",
                    "/chef/dashboard");
        }
    }

    // --- FR-3.2.4 Deactivate Chef ---
    public void deactivateChef(Long id) {
        Chef chef = getChefById(id);
        chef.setStatus(ChefStatus.INACTIVE);
        chefRepository.save(chef);
    }

    // --- FR-3.2.5 Suspend Chef (Temporary) ---
    public void suspendChef(Long id, String reason, int days) {
        Chef chef = getChefById(id);
        chef.setStatus(ChefStatus.SUSPENDED);
        chef.setSuspensionReason(reason);
        chef.setSuspensionEndDate(LocalDateTime.now().plusDays(days));
        chefRepository.save(chef);

        // Notify Chef
        notificationService.sendNotification(
                chef.getUser().getEmail(),
                com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                "Account Suspended",
                "Your account has been suspended for " + days + " days. Reason: " + reason,
                "/chef/suspended");

        // Notify Customers with Active Bookings
        notifyAffectedCustomers(chef, "Urgent: Chef Suspended",
                "The chef for your upcoming booking has been temporarily suspended. We will contact you shortly regarding next steps.");
    }

    // --- FR-3.2.6 Suspend Chef (Permanent) ---
    public void permanentSuspendChef(Long id, String reason) {
        Chef chef = getChefById(id);
        chef.setStatus(ChefStatus.PERMANENTLY_SUSPENDED);
        chef.setSuspensionReason(reason);
        chef.setSuspensionEndDate(null); // Indefinite
        chefRepository.save(chef);

        // Notify Chef
        notificationService.sendNotification(
                chef.getUser().getEmail(),
                com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                "Account Terminated",
                "Your account has been likely permanently suspended due to policy violations. Reason: " + reason,
                "/chef/suspended");

        // Notify Customers with Active Bookings
        notifyAffectedCustomers(chef, "Urgent: Booking Cancelled",
                "The chef for your upcoming booking is no longer available. Your booking will be cancelled and fully refunded.");
    }

    private void notifyAffectedCustomers(Chef chef, String title, String message) {
        // Find corresponding App-side Chef Account by email to find bookings

        com.chefsystem.entity.ChefAccount appChef = chefAccountRepository.findByEmail(chef.getUser().getEmail())
                .orElse(null);
        if (appChef == null)
            return;

        List<com.chefsystem.entity.Booking> bookings = bookingRepository.findByChefId(appChef.getId());

        for (com.chefsystem.entity.Booking booking : bookings) {
            if (booking.getStatus() == BookingStatus.PENDING ||
                    booking.getStatus() == BookingStatus.ACCEPTED ||
                    booking.getStatus() == BookingStatus.IN_PROGRESS) {

                if (booking.getCustomer() != null) {
                    notificationService.sendNotification(
                            booking.getCustomer().getEmail(),
                            com.chefsystem.entity.NotificationType.SYSTEM_ALERT,
                            title,
                            message + " (Booking #" + booking.getId() + ")",
                            "/customer/bookings");
                }
            }
        }
    }

    // --- FR-3.3 Metrics Calculation (Update on read) ---
    // FR-3.3.1 - FR-3.3.5
    @Autowired
    private com.chefsystem.repository.ChefAccountRepository chefAccountRepository;

    @Autowired
    private com.chefsystem.repository.ChefReviewRepository reviewRepository;

    // --- FR-3.3 Metrics Calculation (Update on read) ---
    // FR-3.3.1 - FR-3.3.5
    public void updateMetrics(Long id) {
        Chef chef = getChefById(id);

        // Find corresponding App-side Chef Account by email
        com.chefsystem.entity.ChefAccount chefAccount = chefAccountRepository.findByEmail(chef.getUser().getEmail())
                .orElse(null);

        if (chefAccount != null) {
            Long appChefId = chefAccount.getId();

            long total = bookingRepository.countByChefId(appChefId);
            long completed = bookingRepository.countByChefIdAndStatus(appChefId, BookingStatus.COMPLETED);
            long cancelled = bookingRepository.countByChefIdAndStatus(appChefId, BookingStatus.CANCELLED);
            long accepted = bookingRepository.countByChefIdAndStatus(appChefId, BookingStatus.ACCEPTED);

            // Acceptance Rate
            double acceptance = (total == 0) ? 0.0 : ((double) (accepted + completed) / total) * 100.0;
            chef.setAcceptanceRate(acceptance);

            double cancellation = (total == 0) ? 0.0 : ((double) cancelled / total) * 100.0;
            chef.setCancellationRate(cancellation);

            long complaints = complaintRepository.countByChefId(id); // Complaints might link to Admin Chef ID?
                                                                     // Assuming ComplaintRepository uses Admin Chef ID
                                                                     // as it is in admin package
            chef.setComplaintsCount((int) complaints);

            // Calculate Rating
            Double avgRating = reviewRepository.getAverageRating(appChefId);
            if (avgRating != null) {
                chef.setRating(avgRating);
            }
        } else {
            // Reset if no account found
            chef.setAcceptanceRate(0.0);
            chef.setRating(0.0);
        }

        chefRepository.save(chef);
    }
}
