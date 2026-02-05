package com.chefsystem.service.impl;

import com.chefsystem.repository.BookingRepository;
import com.chefsystem.dto.ChefEarningsDTO;
import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefPayoutSettings;
import com.chefsystem.entity.ChefTransaction;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.ChefPayoutSettingsRepository;
import com.chefsystem.repository.ChefTransactionRepository;
import com.chefsystem.service.ChefPayoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChefPayoutServiceImpl implements ChefPayoutService {

    private final BookingRepository bookingRepository;
    private final ChefTransactionRepository transactionRepository;
    private final ChefAccountRepository chefAccountRepository;
    private final ChefPayoutSettingsRepository payoutSettingsRepository;

    @Override
    public ChefEarningsDTO getEarningsSummary(String chefEmail) {
        ChefAccount chef = getChef(chefEmail);

        BigDecimal totalRevenue = bookingRepository.calculateTotalEarningsForChef(chefEmail,
                com.chefsystem.entity.BookingStatus.COMPLETED);
        if (totalRevenue == null)
            totalRevenue = BigDecimal.ZERO;

        BigDecimal pending = bookingRepository.calculatePendingEarningsForChef(chefEmail, java.util.Arrays.asList(
                com.chefsystem.entity.BookingStatus.ACCEPTED,
                com.chefsystem.entity.BookingStatus.PENDING,
                com.chefsystem.entity.BookingStatus.IN_PROGRESS,
                com.chefsystem.entity.BookingStatus.SERVICE_DONE));
        if (pending == null)
            pending = BigDecimal.ZERO;

        BigDecimal withdrawn = transactionRepository.sumDebitsByChefId(chef.getId());
        if (withdrawn == null)
            withdrawn = BigDecimal.ZERO;

        BigDecimal withdrawable = totalRevenue.subtract(withdrawn);

        return ChefEarningsDTO.builder()
                .totalRevenue(totalRevenue)
                .pending(pending)
                .withdrawn(withdrawn)
                .withdrawable(withdrawable)
                .build();
    }

    @Override
    public List<ChefTransaction> getTransactionHistory(String chefEmail) {
        ChefAccount chef = getChef(chefEmail);
        return transactionRepository.findByChef_IdOrderByCreatedAtDesc(chef.getId());
    }

    @Override
    public ChefPayoutSettings getPayoutSettings(String chefEmail) {
        ChefAccount chef = getChef(chefEmail);
        return payoutSettingsRepository.findByChef_Id(chef.getId())
                .orElse(new ChefPayoutSettings()); // Return empty object if not found
    }

    @Override
    @Transactional
    public ChefPayoutSettings updatePayoutSettings(String chefEmail, ChefPayoutSettings settings) {
        ChefAccount chef = getChef(chefEmail);

        ChefPayoutSettings existing = payoutSettingsRepository.findByChef_Id(chef.getId())
                .orElse(new ChefPayoutSettings());

        existing.setChef(chef);
        existing.setBankAccountNumber(settings.getBankAccountNumber());
        existing.setIfscCode(settings.getIfscCode());
        existing.setBankName(settings.getBankName());
        existing.setAccountHolderName(settings.getAccountHolderName());
        existing.setUpiId(settings.getUpiId());
        if (settings.getStripeAccountId() != null && !settings.getStripeAccountId().isEmpty()) {
            if (!settings.getStripeAccountId().startsWith("acct_")) {
                throw new RuntimeException(
                        "Invalid Stripe Account ID. It should start with 'acct_'. Please do not enter your email address here.");
            }
        }
        existing.setStripeAccountId(settings.getStripeAccountId());
        existing.setPreferredMethod(settings.getPreferredMethod());

        // Auto-verify for simplicity in this demo, or set to pending verification
        existing.setVerified(true);

        return payoutSettingsRepository.save(existing);
    }

    @Override
    @Transactional
    public void requestPayout(String chefEmail, BigDecimal amount) {
        ChefEarningsDTO earnings = getEarningsSummary(chefEmail);
        if (amount.compareTo(earnings.getWithdrawable()) > 0) {
            throw new IllegalArgumentException("Insufficient funds. Available: " + earnings.getWithdrawable());
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }

        ChefAccount chef = getChef(chefEmail);
        ChefTransaction transaction = new ChefTransaction();
        transaction.setChef(chef);
        transaction.setAmount(amount);
        transaction.setType(ChefTransaction.TransactionType.DEBIT);
        transaction.setStatus(ChefTransaction.TransactionStatus.PENDING);
        transaction.setDescription("Payout Request");

        transactionRepository.save(transaction);
    }

    private ChefAccount getChef(String email) {
        return chefAccountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found: " + email));
    }
}
