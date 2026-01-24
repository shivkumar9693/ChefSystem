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

    public List<Dispute> getAllDisputes() {
        return disputeRepository.findAll();
    }

    public Dispute getDisputeById(Long id) {
        return disputeRepository.findById(id).orElseThrow(() -> new RuntimeException("Dispute not found"));
    }

    // FR-8.1.1 Raise Dispute
    public Dispute raiseDispute(Booking booking, User raiser, String reason, String evidenceUrl) {
        Dispute dispute = new Dispute();
        dispute.setBooking(booking);
        dispute.setRaisedBy(raiser);
        dispute.setReason(reason);
        dispute.setEvidenceUrl(evidenceUrl);
        dispute.setStatus(Dispute.DisputeStatus.OPEN);

        disputeRepository.save(dispute);
        logAction(dispute, "CREATE", "Dispute raised by " + raiser.getFullName());

        return dispute;
    }

    // FR-8.1.7 Full Refund Resolution
    public void resolveFullRefund(Long disputeId, String notes) {
        Dispute dispute = getDisputeById(disputeId);
        dispute.setStatus(Dispute.DisputeStatus.RESOLVED);
        dispute.setResolutionNotes(notes);

        // Execute Refund
        paymentService.processRefund(dispute.getBooking(), dispute.getBooking().getTotalAmount(),
                "Dispute Resolution - Full Refund");

        disputeRepository.save(dispute);
        logAction(dispute, "RESOLVE_FULL_REFUND", notes);
    }

    // FR-8.1.8 Partial Refund
    public void resolvePartialRefund(Long disputeId, BigDecimal refundAmount, String notes) {
        Dispute dispute = getDisputeById(disputeId);
        dispute.setStatus(Dispute.DisputeStatus.RESOLVED);
        dispute.setResolutionNotes(notes);

        // Execute Refund
        paymentService.processRefund(dispute.getBooking(), refundAmount, "Dispute Resolution - Partial Refund");

        // If there's remaining execution, maybe payout to chef logic here

        disputeRepository.save(dispute);
        logAction(dispute, "RESOLVE_PARTIAL_REFUND", "Refund: " + refundAmount + ". " + notes);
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
}
