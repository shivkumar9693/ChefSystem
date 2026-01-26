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
            try {
                stripeService.createTransfer(
                        payout.getAmount().doubleValue(),
                        "inr",
                        settings.getStripeAccountId(),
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
}
