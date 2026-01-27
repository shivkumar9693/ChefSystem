package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.Dispute;
import com.chefsystem.admin.service.DisputeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/admin/disputes")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminDisputeController {

    @Autowired
    private DisputeService disputeService;

    @GetMapping
    public String listDisputes(Model model) {
        model.addAttribute("disputes", disputeService.getAllDisputes());
        return "admin/dispute/list";
    }

    @GetMapping("/{id}")
    public String disputeDetails(@PathVariable Long id, Model model) {
        model.addAttribute("dispute", disputeService.getDisputeById(id));
        model.addAttribute("logs", disputeService.getLogs(id));
        return "admin/dispute/detail";
    }

    @PostMapping("/{id}/resolve/refund")
    public String resolveRefund(@PathVariable Long id, @RequestParam BigDecimal amount, @RequestParam String notes,
            RedirectAttributes redirectAttributes) {
        Dispute dispute = disputeService.getDisputeById(id);
        BigDecimal total = dispute.getBooking().getTotalAmount();

        if (amount.compareTo(total) >= 0) {
            disputeService.resolveFullRefund(id, notes);
            redirectAttributes.addFlashAttribute("successMessage", "Dispute resolved via Full Refund of ₹" + total);
        } else {
            disputeService.resolvePartialRefund(id, amount, notes);
            redirectAttributes.addFlashAttribute("successMessage", "Dispute resolved via Partial Refund of ₹" + amount);
        }
        return "redirect:/admin/disputes/" + id;
    }

    @PostMapping("/{id}/resolve/payout")
    public String resolvePayout(@PathVariable Long id, @RequestParam String notes,
            RedirectAttributes redirectAttributes) {
        disputeService.resolveReleaseToChef(id, notes);
        redirectAttributes.addFlashAttribute("successMessage", "Dispute resolved (Funds released to Chef).");
        return "redirect:/admin/disputes/" + id;
    }

    @PostMapping("/{id}/reopen")
    public String reopenDispute(@PathVariable Long id, @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        disputeService.reopenDispute(id, reason);
        redirectAttributes.addFlashAttribute("successMessage", "Dispute reopened.");
        return "redirect:/admin/disputes/" + id;
    }
}
