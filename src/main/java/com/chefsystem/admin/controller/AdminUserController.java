package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.User;
import com.chefsystem.admin.service.UserManagementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminUserController {

    @Autowired
    private UserManagementService userService;

    // FR-4.1.1 & FR-4.1.2 List and Search
    @GetMapping
    public String listUsers(@RequestParam(required = false) String query, Model model) {
        if (query != null && !query.isEmpty()) {
            model.addAttribute("users", userService.searchUsers(query));
            model.addAttribute("searchQuery", query);
        } else {
            model.addAttribute("users", userService.getAllCustomers());
        }
        return "admin/user/list";
    }

    // FR-4.1.3 View Profile (Includes FR-4.1.4, FR-4.1.5, FR-4.1.10, FR-4.1.11 via
    // tabs/sections)
    @GetMapping("/{id}")
    public String userDetails(@PathVariable Long id, Model model) {
        User user = userService.getUserById(id);
        model.addAttribute("user", user);
        model.addAttribute("bookings", userService.getUserBookings(id));
        model.addAttribute("payments", userService.getUserPayments(id));
        model.addAttribute("auditLogs", userService.getUserAuditLogs(id));
        return "admin/user/detail";
    }

    // FR-4.1.6 Suspend
    @PostMapping("/{id}/suspend")
    public String suspendUser(@PathVariable Long id, @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        userService.suspendUser(id, reason);
        redirectAttributes.addFlashAttribute("errorMessage", "User suspended successfully.");
        return "redirect:/admin/users/" + id;
    }

    // FR-4.1.7 Block
    @PostMapping("/{id}/block")
    public String blockUser(@PathVariable Long id, @RequestParam String reason, RedirectAttributes redirectAttributes) {
        userService.blockUser(id, reason);
        redirectAttributes.addFlashAttribute("errorMessage", "User blocked permanently.");
        return "redirect:/admin/users/" + id;
    }

    // FR-4.1.8 Reactivate
    @PostMapping("/{id}/reactivate")
    public String reactivateUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        userService.reactivateUser(id);
        redirectAttributes.addFlashAttribute("successMessage", "User account reactivated.");
        return "redirect:/admin/users/" + id;
    }

    // FR-4.1.9 Verification
    @PostMapping("/{id}/verify")
    public String verifyUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        userService.verifyUserManual(id);
        redirectAttributes.addFlashAttribute("successMessage", "User verified manually.");
        return "redirect:/admin/users/" + id;
    }
}
