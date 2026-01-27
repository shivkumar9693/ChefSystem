package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.*;
import com.chefsystem.admin.repository.*;
import com.chefsystem.entity.Booking;
import com.chefsystem.entity.ChefTransaction;
import com.chefsystem.repository.ChefTransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class PayoutService {

    @Autowired
    private PayoutRepository payoutRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private CommissionService commissionService;

    @Autowired
    private com.chefsystem.service.StripeService stripeService;

    @Autowired
    private com.chefsystem.repository.ChefPayoutSettingsRepository payoutSettingsRepository;

    @Autowired
    private ChefTransactionRepository chefTransactionRepository;

    // FR-6.2.4 & FR-6.3.1 Create Payout Record
    public void createPendingPayout(Booking booking) {
        // Calculate Commission
        var commission = commissionService.calculateCommission(booking);
        var netAmount = booking.getTotalAmount().subtract(commission);

        // Update Booking
        booking.setServiceFee(commission);

        Payout payout = new Payout();
        payout.setBooking(booking);
        payout.setChef(booking.getChef());
        payout.setAmount(netAmount);
        payout.setStatus(Payout.PayoutStatus.PENDING);

        payoutRepository.save(payout);
    }

    // FR-6.3.2 Release Payout
    public void releasePayout(Long payoutId) {
        Payout payout = payoutRepository.findById(payoutId).orElseThrow();

        // Attempt actual Stripe Payout if configured
        var settings = payoutSettingsRepository.findByChef_Id(payout.getChef().getId()).orElse(null);
        if (settings != null && settings.getStripeAccountId() != null && !settings.getStripeAccountId().isEmpty()) {
            String stripeId = settings.getStripeAccountId();
            if (!stripeId.startsWith("acct_")) {
                throw new RuntimeException("Payout Blocked: Chef #" + payout.getChef().getId()
                        + " has an invalid Stripe Account ID ('" + stripeId
                        + "'). It must start with 'acct_'. Please ask the chef to update their profile settings.");
            }
            try {
                stripeService.createTransfer(
                        payout.getAmount().doubleValue(),
                        "inr",
                        stripeId,
                        "Payout for Booking BK-" + payout.getBooking().getId());
            } catch (Exception e) {
                payout.setStatus(Payout.PayoutStatus.FAILED);
                payoutRepository.save(payout);
                throw new RuntimeException("Stripe Transfer failed: " + e.getMessage());
            }
        }

        payout.setStatus(Payout.PayoutStatus.RELEASED);
        payout.setProcessedAt(LocalDateTime.now());
        payoutRepository.save(payout);

        // FR-6.4.3 Log
        logTransaction(payout.getBooking(), Transaction.TransactionType.PAYOUT_OUT, payout.getAmount(),
                "PAYOUT_" + payoutId, "Released to Chef via Stripe/Manual");
    }

    // FR-6.3.3 Manual Approval (Simulated by transition from On Hold -> Release)
    public void holdPayout(Long payoutId) {
        Payout payout = payoutRepository.findById(payoutId).orElseThrow();
        payout.setStatus(Payout.PayoutStatus.ON_HOLD);
        payoutRepository.save(payout);
    }

    public List<Payout> getAllPayouts() {
        return payoutRepository.findAll();
    }

    // Manual Withdrawal Requests (DEBIT Transactions)
    public List<ChefTransaction> getPendingWithdrawalRequests() {
        return chefTransactionRepository.findAll().stream()
                .filter(t -> t.getType() == ChefTransaction.TransactionType.DEBIT
                        && t.getStatus() == ChefTransaction.TransactionStatus.PENDING)
                .collect(java.util.stream.Collectors.toList());
    }

    public void processWithdrawal(Long transactionId, boolean approve) {
        ChefTransaction transaction = chefTransactionRepository.findById(transactionId).orElseThrow();
        if (approve) {
            transaction.setStatus(ChefTransaction.TransactionStatus.COMPLETED);

            // Log in admin side as well for accounting
            logTransaction(null, Transaction.TransactionType.PAYOUT_OUT, transaction.getAmount(),
                    "WITHDRAW_" + transactionId, "Manual withdrawal approved");
        } else {
            transaction.setStatus(ChefTransaction.TransactionStatus.FAILED);
        }
        chefTransactionRepository.save(transaction);
    }

    // FR-8.1.7: Cancel Payout (e.g., due to dispute)
    public void cancelPayout(Long bookingId, String reason) {
        payoutRepository.findByBookingId(bookingId).ifPresent(payout -> {
            if (payout.getStatus() == Payout.PayoutStatus.PENDING
                    || payout.getStatus() == Payout.PayoutStatus.ON_HOLD) {
                payout.setStatus(Payout.PayoutStatus.FAILED);
                payoutRepository.save(payout);
                logTransaction(payout.getBooking(), Transaction.TransactionType.PAYOUT_OUT, payout.getAmount().negate(),
                        "CANCEL_" + bookingId, "Payout cancelled due to: " + reason);

                // --- CHEF NOTIFICATION BRIDGE ---
                logChefTransaction(payout.getBooking(), ChefTransaction.TransactionType.DEBIT, payout.getAmount(),
                        "Deduction due to Dispute: " + reason);
            }
        });
    }

    // FR-8.1.8: Adjust Payout (Partial refund case)
    public void adjustPayout(Long bookingId, java.math.BigDecimal reductionAmount, String reason) {
        payoutRepository.findByBookingId(bookingId).ifPresent(payout -> {
            if (payout.getStatus() == Payout.PayoutStatus.PENDING
                    || payout.getStatus() == Payout.PayoutStatus.ON_HOLD) {
                java.math.BigDecimal newAmount = payout.getAmount().subtract(reductionAmount);
                if (newAmount.compareTo(java.math.BigDecimal.ZERO) < 0)
                    newAmount = java.math.BigDecimal.ZERO;

                payout.setAmount(newAmount);
                payoutRepository.save(payout);
                logTransaction(payout.getBooking(), Transaction.TransactionType.PAYOUT_OUT, reductionAmount.negate(),
                        "ADJUST_" + bookingId, "Payout reduced by " + reductionAmount + " due to: " + reason);

                // --- CHEF NOTIFICATION BRIDGE ---
                logChefTransaction(payout.getBooking(), ChefTransaction.TransactionType.DEBIT, reductionAmount,
                        "Deduction due to Dispute: " + reason);
            }
        });
    }

    private void logTransaction(Booking b, Transaction.TransactionType type, java.math.BigDecimal amt, String ref,
            String desc) {
        Transaction t = new Transaction();
        t.setBooking(b);
        t.setType(type);
        t.setAmount(amt);
        t.setReferenceId(ref);
        t.setDescription(desc);
        transactionRepository.save(t);
    }

    private void logChefTransaction(Booking b, ChefTransaction.TransactionType type, java.math.BigDecimal amt,
            String desc) {
        ChefTransaction ct = new ChefTransaction();
        ct.setChef(b.getChef());
        ct.setBooking(b);
        ct.setType(type);
        ct.setAmount(amt);
        ct.setDescription(desc);
        ct.setStatus(ChefTransaction.TransactionStatus.COMPLETED);
        chefTransactionRepository.save(ct);
    }
}
