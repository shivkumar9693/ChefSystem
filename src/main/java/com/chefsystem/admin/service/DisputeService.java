package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.*;
import com.chefsystem.admin.repository.*;
import com.chefsystem.entity.Booking;
import com.chefsystem.security.AdminUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class DisputeService {

    @Autowired
    private DisputeRepository disputeRepository;

    @Autowired
    private DisputeAuditLogRepository auditLogRepository;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PayoutService payoutService;

    @Autowired
    private com.chefsystem.service.NotificationService notificationService;

    @Autowired
    private BookingAuditLogRepository bookingAuditLogRepository;

    public List<Dispute> getAllDisputes() {
        return disputeRepository.findAll();
    }

    public Dispute getDisputeById(Long id) {
        return disputeRepository.findById(id).orElseThrow(() -> new RuntimeException("Dispute not found"));
    }

    // FR-8.1.1 Raise Dispute (Admin/Internal)
    public Dispute raiseDispute(Booking booking, User raiser, String reason, String evidenceUrl) {
        Dispute dispute = new Dispute();
        dispute.setBooking(booking);
        dispute.setRaisedBy(raiser);
        dispute.setReason(reason);
        dispute.setEvidenceUrl(evidenceUrl);
        dispute.setStatus(Dispute.DisputeStatus.OPEN);

        disputeRepository.save(dispute);
        logAction(dispute, "CREATE", "Dispute raised by Admin/System: " + raiser.getFullName());

        return dispute;
    }

    // New: Raise Dispute (Customer)
    public Dispute raiseCustomerDispute(Booking booking, com.chefsystem.entity.Customer customer, String reason,
            String evidenceUrl) {
        if (!booking.isPaid()) {
            throw new RuntimeException(
                    "Cannot raise a dispute for an unpaid booking. Please complete payment first or contact support.");
        }
        Dispute dispute = new Dispute();
        dispute.setBooking(booking);
        dispute.setCustomer(customer);
        dispute.setReason(reason);
        dispute.setEvidenceUrl(evidenceUrl);
        dispute.setStatus(Dispute.DisputeStatus.OPEN);

        disputeRepository.save(dispute);
        logAction(dispute, "CREATE_CUSTOMER", "Dispute raised by Customer: " + customer.getFullName());

        return dispute;
    }

    // FR-8.1.7 Full Refund Resolution
    public void resolveFullRefund(Long disputeId, String notes) {
        Dispute dispute = getDisputeById(disputeId);
        if (!dispute.getBooking().isPaid()) {
            throw new RuntimeException("Resolution Failed: This booking was never paid, so no refund can be issued.");
        }
        dispute.setStatus(Dispute.DisputeStatus.RESOLVED);
        dispute.setResolutionNotes(notes);

        // Execute Refund
        paymentService.processRefund(dispute.getBooking(), dispute.getBooking().getTotalAmount(),
                "Dispute Resolution - Full Refund");

        // FR-8.1.7: Deduct from Chef (Cancel Payout)
        payoutService.cancelPayout(dispute.getBooking().getId(),
                "Full refund issued to customer via dispute " + disputeId);

        disputeRepository.save(dispute);
        logAction(dispute, "RESOLVE_FULL_REFUND", notes);
        logBookingAudit(dispute.getBooking(), "DISPUTE_REFUND_FULL",
                "Booking fully refunded via dispute #" + disputeId + ". " + notes);

        // Notify Parties
        notificationService.sendNotification(dispute.getBooking().getCustomer().getEmail(),
                com.chefsystem.entity.NotificationType.FINANCIAL, "Dispute Resolved: Full Refund",
                "Your dispute for booking #" + dispute.getBooking().getId()
                        + " has been resolved with a full refund of ₹"
                        + dispute.getBooking().getTotalAmount(),
                "/customer/bookings/" + dispute.getBooking().getId() + "/details");

        notificationService.sendNotification(dispute.getBooking().getChef().getEmail(),
                com.chefsystem.entity.NotificationType.FINANCIAL, "Dispute Resolution Alert",
                "A full refund was issued for booking #" + dispute.getBooking().getId()
                        + " due to a dispute. Payout has been cancelled.",
                "/chef/dashboard");
    }

    // FR-8.1.8 Partial Refund
    public void resolvePartialRefund(Long disputeId, BigDecimal refundAmount, String notes) {
        Dispute dispute = getDisputeById(disputeId);
        if (!dispute.getBooking().isPaid()) {
            throw new RuntimeException("Resolution Failed: This booking was never paid, so no refund can be issued.");
        }
        dispute.setStatus(Dispute.DisputeStatus.RESOLVED);
        dispute.setResolutionNotes(notes);

        // Execute Refund
        paymentService.processRefund(dispute.getBooking(), refundAmount, "Dispute Resolution - Partial Refund");

        // FR-8.1.8: Deduct from Chef (Adjust Payout)
        payoutService.adjustPayout(dispute.getBooking().getId(), refundAmount,
                "Partial refund issued to customer via dispute #" + disputeId);

        disputeRepository.save(dispute);
        logAction(dispute, "RESOLVE_PARTIAL_REFUND", "Refund: " + refundAmount + ". " + notes);
        logBookingAudit(dispute.getBooking(), "DISPUTE_REFUND_PARTIAL",
                "Partial refund of ₹" + refundAmount + " issued via dispute #" + disputeId + ". " + notes);

        // Notify Parties
        notificationService.sendNotification(dispute.getBooking().getCustomer().getEmail(),
                com.chefsystem.entity.NotificationType.FINANCIAL, "Dispute Resolved: Partial Refund",
                "Your dispute for booking #" + dispute.getBooking().getId()
                        + " has been resolved with a partial refund of ₹"
                        + refundAmount,
                "/customer/bookings/" + dispute.getBooking().getId() + "/details");

        notificationService.sendNotification(dispute.getBooking().getChef().getEmail(),
                com.chefsystem.entity.NotificationType.FINANCIAL, "Dispute Resolution Alert",
                "A partial refund of ₹" + refundAmount + " was issued for booking #" + dispute.getBooking().getId()
                        + " due to a dispute. Payout has been adjusted.",
                "/chef/dashboard");
    }

    // FR-8.1.9 Release to Chef
    public void resolveReleaseToChef(Long disputeId, String notes) {
        Dispute dispute = getDisputeById(disputeId);
        dispute.setStatus(Dispute.DisputeStatus.RESOLVED); // Should be REJECTED effectively for user? Or Resolved in
                                                           // favor of chef
        dispute.setResolutionNotes(notes);

        // Trigger Payout Release logic (Assuming Payout exists for this booking)
        // payoutService.releasePayoutForBooking(dispute.getBooking().getId()); //
        // Placeholder

        disputeRepository.save(dispute);
        logAction(dispute, "RESOLVE_PAYOUT_CHEF", notes);
        logBookingAudit(dispute.getBooking(), "DISPUTE_RELEASE_CHEF",
                "Dispute #" + disputeId + " closed in favor of Chef. Funds released. " + notes);

        // Notify Parties
        notificationService.sendNotification(dispute.getBooking().getCustomer().getEmail(),
                com.chefsystem.entity.NotificationType.SYSTEM, "Dispute Closed",
                "The dispute for booking #" + dispute.getBooking().getId()
                        + " has been reviewed and closed by admin. Decision: Funds released to chef.",
                "/customer/bookings/" + dispute.getBooking().getId() + "/details");

        notificationService.sendNotification(dispute.getBooking().getChef().getEmail(),
                com.chefsystem.entity.NotificationType.FINANCIAL, "Dispute Dismissed",
                "The dispute for booking #" + dispute.getBooking().getId()
                        + " has been dismissed. Your payout remains active.",
                "/chef/dashboard");
    }

    // New: Submission of Chef's side of the story
    public void submitChefResponse(Long disputeId, String chefEmail, String response) {
        Dispute dispute = getDisputeById(disputeId);

        // Security Check
        if (!dispute.getBooking().getChef().getEmail().equals(chefEmail)) {
            throw new RuntimeException("Unauthorized: You are not the chef for this booking.");
        }

        dispute.setChefResponse(response);
        dispute.setChefResponseAt(java.time.LocalDateTime.now());
        if (dispute.getStatus() == Dispute.DisputeStatus.OPEN) {
            dispute.setStatus(Dispute.DisputeStatus.UNDER_REVIEW);
        }

        disputeRepository.save(dispute);
        logAction(dispute, "CHEF_RESPONSE", "Chef provided an explanation: " + response);
        logBookingAudit(dispute.getBooking(), "DISPUTE_CHEF_RESPONSE",
                "Chef submitted a response to dispute #" + disputeId);
    }

    // FR-8.1.13 Reopen
    public void reopenDispute(Long disputeId, String reason) {
        Dispute dispute = getDisputeById(disputeId);
        dispute.setStatus(Dispute.DisputeStatus.UNDER_REVIEW);
        dispute.setReopened(true);
        dispute.setResolutionNotes(null); // Clear previous resolution?

        disputeRepository.save(dispute);
        logAction(dispute, "REOPEN", reason);
    }

    public List<DisputeAuditLog> getLogs(Long disputeId) {
        return auditLogRepository.findByDisputeIdOrderByCreatedAtDesc(disputeId);
    }

    private void logAction(Dispute dispute, String action, String details) {
        DisputeAuditLog log = new DisputeAuditLog();
        log.setDispute(dispute);
        log.setAction(action);
        log.setDetails(details);

        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof AdminUserDetails) {
                log.setPerformedBy(((AdminUserDetails) principal).getUsername());
            } else {
                log.setPerformedBy("System");
            }
        } catch (Exception e) {
            log.setPerformedBy("System");
        }

        auditLogRepository.save(log);
    }

    private void logBookingAudit(Booking booking, String action, String details) {
        BookingAuditLog log = new BookingAuditLog();
        log.setBooking(booking);
        log.setAction(action);
        log.setDetails(details);

        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof AdminUserDetails) {
                log.setAdminEmail(((AdminUserDetails) principal).getUsername());
            } else {
                log.setAdminEmail("SYSTEM");
            }
        } catch (Exception e) {
            log.setAdminEmail("SYSTEM");
        }

        bookingAuditLogRepository.save(log);
    }
}
