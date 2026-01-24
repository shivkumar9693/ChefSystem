package com.chefsystem.admin.controller;

import com.chefsystem.admin.service.AdminUserFeaturesService;
import com.chefsystem.entity.Customer;
import com.chefsystem.admin.entity.Payment;
import com.chefsystem.admin.entity.Dispute;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/admin/customer-features")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
@RequiredArgsConstructor
public class AdminCustomerFeaturesController {

    private final AdminUserFeaturesService adminUserFeaturesService;

    // FR-12.1 Manage Users
    @GetMapping("/users")
    public String listCustomers(Model model) {
        List<Customer> customers = adminUserFeaturesService.getAllCustomers();
        model.addAttribute("customers", customers);
        return "admin/customer-features/user-list";
    }

    // FR-12.2 Block User
    @PostMapping("/users/{id}/block")
    public String blockCustomer(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            adminUserFeaturesService.blockCustomer(id);
            redirectAttributes.addFlashAttribute("successMessage", "Customer blocked successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error blocking customer: " + e.getMessage());
        }
        return "redirect:/admin/customer-features/users";
    }

    // FR-12.3 Unblock User
    @PostMapping("/users/{id}/unblock")
    public String unblockCustomer(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            adminUserFeaturesService.unblockCustomer(id);
            redirectAttributes.addFlashAttribute("successMessage", "Customer unblocked successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error unblocking customer: " + e.getMessage());
        }
        return "redirect:/admin/customer-features/users";
    }

    // FR-12.5 Booking Transactions
    @GetMapping("/transactions")
    public String listTransactions(Model model) {
        List<Payment> payments = adminUserFeaturesService.getAllTransactions();
        model.addAttribute("payments", payments);
        return "admin/customer-features/transactions";
    }

    // FR-12.7 Refund Management
    @PostMapping("/transactions/{id}/refund")
    public String initiateRefund(@PathVariable Long id,
            @RequestParam BigDecimal amount,
            @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        try {
            adminUserFeaturesService.initiateRefund(id, amount, reason);
            redirectAttributes.addFlashAttribute("successMessage", "Refund initiated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Refund failed: " + e.getMessage());
        }
        return "redirect:/admin/customer-features/transactions";
    }

    // FR-12.9 Dispute Management
    @GetMapping("/disputes")
    public String listDisputes(Model model) {
        List<Dispute> disputes = adminUserFeaturesService.getAllDisputes();
        model.addAttribute("disputes", disputes);
        return "admin/customer-features/disputes";
    }

    // FR-12.10 Resolve Dispute
    @PostMapping("/disputes/{id}/resolve")
    public String resolveDispute(@PathVariable Long id,
            @RequestParam String resolution,
            RedirectAttributes redirectAttributes) {
        try {
            adminUserFeaturesService.resolveDispute(id, resolution);
            redirectAttributes.addFlashAttribute("successMessage", "Dispute resolved.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error resolving dispute: " + e.getMessage());
        }
        return "redirect:/admin/customer-features/disputes";
    }
}
