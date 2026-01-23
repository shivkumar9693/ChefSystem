package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.Chef;
import com.chefsystem.admin.entity.ChefStatus;
import com.chefsystem.admin.service.AdminChefManagementService;
import com.chefsystem.admin.service.ChefManagementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/admin/chefs")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminChefController {

    @Autowired
    private ChefManagementService chefService;

    @Autowired(required = false)
    private AdminChefManagementService adminChefService;

    @GetMapping
    public String listChefs(Model model) {
        model.addAttribute("chefs", chefService.getAllChefs());
        return "admin/chef/list";
    }

    @GetMapping("/applications")
    public String listApplications(Model model) {
        model.addAttribute("chefs", chefService.getPendingApplications());
        return "admin/chef/applications";
    }

    @GetMapping("/{id}")
    public String chefDetails(@PathVariable Long id, Model model) {
        // Update metrics before viewing
        chefService.updateMetrics(id);
        Chef chef = chefService.getChefById(id);
        model.addAttribute("chef", chef);

        // FR-10.1.5 & 10.1.6: Add earnings and payout data if service available
        if (adminChefService != null) {
            try {
                model.addAttribute("earnings", adminChefService.getChefEarnings(id));
                model.addAttribute("payoutStatus", adminChefService.getChefPayoutStatus(id));
            } catch (Exception e) {
                // Service not fully configured yet - ignore
            }
        }

        return "admin/chef/detail";
    }

    @PostMapping("/{id}/approve")
    public String approveChef(@PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        chefService.approveChef(id);

        // Also call adminChefService to send notification
        if (adminChefService != null) {
            try {
                adminChefService.approveChef(id, userDetails.getUsername(), "Approved by admin");
            } catch (Exception e) {
                // Notification failed but approval succeeded
            }
        }

        redirectAttributes.addFlashAttribute("successMessage", "Chef approved successfully.");
        return "redirect:/admin/chefs/applications";
    }

    @PostMapping("/{id}/reject")
    public String rejectChef(@PathVariable Long id, @RequestParam String reason,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        chefService.rejectChef(id, reason);

        // Also call adminChefService to send notification
        if (adminChefService != null) {
            try {
                adminChefService.rejectChef(id, userDetails.getUsername(), reason);
            } catch (Exception e) {
                // Notification failed but rejection succeeded
            }
        }

        redirectAttributes.addFlashAttribute("errorMessage", "Chef application rejected.");
        return "redirect:/admin/chefs/applications";
    }

    @PostMapping("/{id}/request-changes")
    public String requestChanges(@PathVariable Long id, @RequestParam String comments,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        chefService.requestChanges(id, comments);

        if (adminChefService != null) {
            try {
                adminChefService.requestChanges(id, userDetails.getUsername(), comments);
            } catch (Exception e) {
            }
        }

        redirectAttributes.addFlashAttribute("successMessage", "Requested changes from chef.");
        return "redirect:/admin/chefs/applications";
    }

    @PostMapping("/{id}/activate")
    public String activateChef(@PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        chefService.activateChef(id);

        if (adminChefService != null) {
            try {
                adminChefService.activateChef(id, userDetails.getUsername());
            } catch (Exception e) {
            }
        }

        redirectAttributes.addFlashAttribute("successMessage", "Chef activated.");
        return "redirect:/admin/chefs/" + id;
    }

    @PostMapping("/{id}/deactivate")
    public String deactivateChef(@PathVariable Long id,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        chefService.deactivateChef(id);

        if (adminChefService != null) {
            try {
                adminChefService.deactivateChef(id, userDetails.getUsername(), reason);
            } catch (Exception e) {
            }
        }

        redirectAttributes.addFlashAttribute("successMessage", "Chef deactivated.");
        return "redirect:/admin/chefs/" + id;
    }

    @GetMapping("/{id}/suspend")
    public String suspendChefGet(@PathVariable Long id) {
        return "redirect:/admin/chefs/" + id;
    }

    @PostMapping("/{id}/suspend")
    public String suspendChef(@PathVariable Long id, @RequestParam String reason,
            @RequestParam(defaultValue = "7") int days,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        chefService.suspendChef(id, reason, days);

        // Also call adminChefService to send notification
        if (adminChefService != null) {
            try {
                adminChefService.suspendChef(id, userDetails.getUsername(), reason);
            } catch (Exception e) {
                // Notification failed but suspension succeeded
            }
        }

        redirectAttributes.addFlashAttribute("errorMessage", "Chef temporarily suspended.");
        return "redirect:/admin/chefs/" + id;
    }

    @PostMapping("/{id}/suspend-permanent")
    public String suspendChefPermanent(@PathVariable Long id, @RequestParam String reason,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        chefService.permanentSuspendChef(id, reason);

        // Also call adminChefService to send notification
        if (adminChefService != null) {
            try {
                adminChefService.suspendChef(id, userDetails.getUsername(), reason);
            } catch (Exception e) {
                // Notification failed but suspension succeeded
            }
        }

        redirectAttributes.addFlashAttribute("errorMessage", "Chef permanently suspended.");
        return "redirect:/admin/chefs/" + id;
    }

    // FR-10.1.8: Ban Chef Account
    @PostMapping("/{id}/ban")
    public String banChef(@PathVariable Long id, @RequestParam String reason,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (adminChefService != null) {
            adminChefService.banChef(id, userDetails.getUsername(), reason);
        }
        redirectAttributes.addFlashAttribute("errorMessage", "Chef banned permanently.");
        return "redirect:/admin/chefs/" + id;
    }

    // FR-10.1.3: ID Verification
    @PostMapping("/{id}/verify-id")
    public String verifyChefId(@PathVariable Long id,
            @RequestParam boolean approved,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (adminChefService != null) {
            adminChefService.verifyChefId(id, userDetails.getUsername(), approved, reason);
        }
        redirectAttributes.addFlashAttribute("successMessage", approved ? "ID verified" : "ID rejected");
        return "redirect:/admin/chefs/" + id;
    }

    @PostMapping("/{id}/update")
    public String updateChefProfile(@PathVariable Long id, @ModelAttribute Chef chef,
            RedirectAttributes redirectAttributes) {
        chefService.updateChefProfile(id, chef);
        redirectAttributes.addFlashAttribute("successMessage", "Chef profile updated.");
        return "redirect:/admin/chefs/" + id;
    }

    // FR-10.1.4: Commission Setup
    @GetMapping("/commission")
    public String commissionSettings(Model model) {
        if (adminChefService != null) {
            model.addAttribute("currentCommission", adminChefService.getCurrentCommission());
        }
        return "admin/chef/commission";
    }

    @PostMapping("/commission")
    public String updateCommission(@RequestParam BigDecimal percentage,
            @RequestParam(required = false) String description,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (adminChefService != null) {
            adminChefService.updateCommission(percentage, userDetails.getUsername(), description);
        }
        redirectAttributes.addFlashAttribute("successMessage", "Commission updated to " + percentage + "%");
        return "redirect:/admin/chefs/commission";
    }

    // FR-10.1.5: View Chef Earnings
    @GetMapping("/earnings")
    public String viewEarnings(@RequestParam(defaultValue = "0") int page, Model model) {
        if (adminChefService != null) {
            model.addAttribute("earnings", adminChefService.getAllChefEarnings(PageRequest.of(page, 20)));
        }
        model.addAttribute("currentPage", page);
        return "admin/chef/earnings";
    }

    // FR-10.1.6: Payout Status Tracking
    @GetMapping("/payouts")
    public String viewPayouts(@RequestParam(defaultValue = "0") int page, Model model) {
        if (adminChefService != null) {
            model.addAttribute("payouts", adminChefService.getAllPayoutStatuses(PageRequest.of(page, 20)));
        }
        model.addAttribute("currentPage", page);
        return "admin/chef/payouts";
    }

    // FR-10.1.9: Audit Actions
    @GetMapping("/audit-logs")
    public String viewAuditLogs(Model model) {
        if (adminChefService != null) {
            model.addAttribute("logs", adminChefService.getAuditLogs(100));
        }
        return "admin/chef/audit-logs";
    }
}
