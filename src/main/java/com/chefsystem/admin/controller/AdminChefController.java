package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.Chef;
import com.chefsystem.admin.entity.ChefStatus;
import com.chefsystem.admin.service.ChefManagementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/chefs")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminChefController {

    @Autowired
    private ChefManagementService chefService;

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
        return "admin/chef/detail";
    }

    @PostMapping("/{id}/approve")
    public String approveChef(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        chefService.approveChef(id);
        redirectAttributes.addFlashAttribute("successMessage", "Chef approved successfully.");
        return "redirect:/admin/chefs/applications";
    }

    @PostMapping("/{id}/reject")
    public String rejectChef(@PathVariable Long id, @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        chefService.rejectChef(id, reason);
        redirectAttributes.addFlashAttribute("errorMessage", "Chef application rejected.");
        return "redirect:/admin/chefs/applications";
    }

    @PostMapping("/{id}/request-changes")
    public String requestChanges(@PathVariable Long id, @RequestParam String comments,
            RedirectAttributes redirectAttributes) {
        chefService.requestChanges(id, comments);
        redirectAttributes.addFlashAttribute("successMessage", "Requested changes from chef.");
        return "redirect:/admin/chefs/applications";
    }

    @PostMapping("/{id}/activate")
    public String activateChef(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        chefService.activateChef(id);
        redirectAttributes.addFlashAttribute("successMessage", "Chef activated.");
        return "redirect:/admin/chefs/" + id;
    }

    @PostMapping("/{id}/deactivate")
    public String deactivateChef(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        chefService.deactivateChef(id);
        redirectAttributes.addFlashAttribute("successMessage", "Chef deactivated.");
        return "redirect:/admin/chefs/" + id;
    }

    @GetMapping("/{id}/suspend")
    public String suspendChefGet(@PathVariable Long id) {
        return "redirect:/admin/chefs/" + id;
    }

    @PostMapping("/{id}/suspend")
    public String suspendChef(@PathVariable Long id, @RequestParam String reason,
            @RequestParam(defaultValue = "7") int days, RedirectAttributes redirectAttributes) {
        chefService.suspendChef(id, reason, days);
        redirectAttributes.addFlashAttribute("errorMessage", "Chef temporarily suspended.");
        return "redirect:/admin/chefs/" + id;
    }

    @PostMapping("/{id}/suspend-permanent")
    public String suspendChefPermanent(@PathVariable Long id, @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        chefService.permanentSuspendChef(id, reason);
        redirectAttributes.addFlashAttribute("errorMessage", "Chef permanently suspended.");
        return "redirect:/admin/chefs/" + id;
    }

    @PostMapping("/{id}/update")
    public String updateChefProfile(@PathVariable Long id, @ModelAttribute Chef chef,
            RedirectAttributes redirectAttributes) {
        chefService.updateChefProfile(id, chef);
        redirectAttributes.addFlashAttribute("successMessage", "Chef profile updated.");
        return "redirect:/admin/chefs/" + id;
    }
}
