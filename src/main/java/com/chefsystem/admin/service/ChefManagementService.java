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

@Service
@Transactional
public class ChefManagementService {

    @Autowired
    private ChefRepository chefRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ComplaintRepository complaintRepository;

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
        // Send email notification (omitted for brevity)
    }

    // --- FR-3.1.6 Reject Chef ---
    public void rejectChef(Long id, String reason) {
        Chef chef = getChefById(id);
        chef.setStatus(ChefStatus.REJECTED);
        chef.setRejectionReason(reason);
        chefRepository.save(chef);
    }

    // --- FR-3.1.7 Request Profile Changes ---
    public void requestChanges(Long id, String comments) {
        Chef chef = getChefById(id);
        chef.setStatus(ChefStatus.CHANGES_REQUESTED);
        // We can append comments to rejectionReason or a separate field.
        // Using rejectionReason just to store the last admin feedback.
        chef.setRejectionReason(comments);
        chefRepository.save(chef);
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
                || chef.getStatus() == ChefStatus.SUSPENDED) {
            chef.setStatus(ChefStatus.APPROVED);
            chef.setSuspensionEndDate(null);
            chef.setSuspensionReason(null);
            chefRepository.save(chef);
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
    }

    // --- FR-3.2.6 Suspend Chef (Permanent) ---
    public void permanentSuspendChef(Long id, String reason) {
        Chef chef = getChefById(id);
        chef.setStatus(ChefStatus.PERMANENTLY_SUSPENDED);
        chef.setSuspensionReason(reason);
        chef.setSuspensionEndDate(null); // Indefinite
        chefRepository.save(chef);
    }

    // --- FR-3.3 Metrics Calculation (Update on read) ---
    // FR-3.3.1 - FR-3.3.5
    public void updateMetrics(Long id) {
        Chef chef = getChefById(id);
        long total = bookingRepository.countByChefId(id);
        long completed = bookingRepository.countByChefIdAndStatus(id, BookingStatus.COMPLETED);
        long cancelled = bookingRepository.countByChefIdAndStatus(id, BookingStatus.CANCELLED);
        long accepted = bookingRepository.countByChefIdAndStatus(id, BookingStatus.ACCEPTED);

        // Acceptance Rate: (Confirmed + Completed) / (Total - CancelledByCustomer?)
        // Simplifying: (Confirmed + Completed + Cancelled) usually = Total.
        // Logic: (Confirmed + Completed) / Total Requests.
        // Assuming all bookings start as Pending.

        double acceptance = (total == 0) ? 0.0 : ((double) (accepted + completed) / total) * 100.0;
        double cancellation = (total == 0) ? 0.0 : ((double) cancelled / total) * 100.0;

        chef.setAcceptanceRate(acceptance);
        chef.setCancellationRate(cancellation);

        long complaints = complaintRepository.countByChefId(id);
        chef.setComplaintsCount((int) complaints);

        chefRepository.save(chef);
    }
}
