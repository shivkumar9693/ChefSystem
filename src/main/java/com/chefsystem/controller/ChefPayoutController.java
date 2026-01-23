package com.chefsystem.controller;

import com.chefsystem.entity.ChefPayoutSettings;
import com.chefsystem.service.ChefDashboardService;
import com.chefsystem.service.ChefPayoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/chef")
@RequiredArgsConstructor
public class ChefPayoutController {

    private final ChefPayoutService payoutService;
    private final ChefDashboardService dashboardService; // Reusing for common profile data if needed

    @GetMapping("/payouts")
    public String viewPayouts(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();

        model.addAttribute("chef", dashboardService.getChefProfile(email));
        model.addAttribute("earnings", payoutService.getEarningsSummary(email));
        model.addAttribute("transactions", payoutService.getTransactionHistory(email));
        model.addAttribute("payoutSettings", payoutService.getPayoutSettings(email));
        model.addAttribute("payoutMethods", ChefPayoutSettings.PayoutMethod.values());

        return "chef/payouts";
    }

    @PostMapping("/payouts/settings")
    public String updateSettings(@ModelAttribute ChefPayoutSettings settings,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            payoutService.updatePayoutSettings(userDetails.getUsername(), settings);
            redirectAttributes.addFlashAttribute("success", "Payout settings updated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to update settings: " + e.getMessage());
        }
        return "redirect:/chef/payouts";
    }

    @PostMapping("/payouts/withdraw")
    public String requestWithdrawal(@RequestParam BigDecimal amount,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            payoutService.requestPayout(userDetails.getUsername(), amount);
            redirectAttributes.addFlashAttribute("success", "Withdrawal request submitted.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Withdrawal failed: " + e.getMessage());
        }
        return "redirect:/chef/payouts";
    }
}
