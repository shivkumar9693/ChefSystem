package com.chefsystem.admin.controller;

import com.chefsystem.admin.service.CommissionService;
import com.chefsystem.admin.service.PayoutService;
import com.chefsystem.admin.repository.PaymentRepository;
import com.chefsystem.admin.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/admin/finance")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminFinanceController {

    @Autowired
    private PayoutService payoutService;

    @Autowired
    private CommissionService commissionService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @GetMapping("/payouts")
    public String viewPayouts(Model model) {
        model.addAttribute("payouts", payoutService.getAllPayouts());
        model.addAttribute("withdrawalRequests", payoutService.getPendingWithdrawalRequests());
        return "admin/finance/payouts";
    }

    @PostMapping("/payouts/{id}/release")
    public String releasePayout(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        payoutService.releasePayout(id);
        redirectAttributes.addFlashAttribute("successMessage", "Payout released successfully.");
        return "redirect:/admin/finance/payouts";
    }

    @PostMapping("/payouts/{id}/hold")
    public String holdPayout(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        payoutService.holdPayout(id);
        redirectAttributes.addFlashAttribute("errorMessage", "Payout placed on hold.");
        return "redirect:/admin/finance/payouts";
    }

    @PostMapping("/withdrawals/{id}/approve")
    public String approveWithdrawal(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        payoutService.processWithdrawal(id, true);
        redirectAttributes.addFlashAttribute("successMessage", "Withdrawal request approved.");
        return "redirect:/admin/finance/payouts";
    }

    @PostMapping("/withdrawals/{id}/reject")
    public String rejectWithdrawal(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        payoutService.processWithdrawal(id, false);
        redirectAttributes.addFlashAttribute("errorMessage", "Withdrawal request rejected.");
        return "redirect:/admin/finance/payouts";
    }

    @GetMapping("/transactions")
    public String viewTransactions(Model model) {
        model.addAttribute("transactions", transactionRepository.findAll());
        return "admin/finance/transactions";
    }

    @GetMapping("/settings")
    public String financeSettings(Model model) {
        // Just show simple updated form
        return "admin/finance/settings";
    }

    @PostMapping("/commission/update")
    public String updateGlobalCommission(@RequestParam BigDecimal rate, RedirectAttributes redirectAttributes) {
        commissionService.setGlobalRate(rate);
        redirectAttributes.addFlashAttribute("successMessage", "Global commission rate updated.");
        return "redirect:/admin/finance/settings";
    }
}
