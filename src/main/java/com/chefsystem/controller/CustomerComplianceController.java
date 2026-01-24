package com.chefsystem.controller;

import com.chefsystem.dto.DataAccessRequestDTO;
import com.chefsystem.entity.AuditLog;
import com.chefsystem.entity.DataAccessRequest;
import com.chefsystem.admin.entity.User;
import com.chefsystem.security.CustomUserDetails;
import com.chefsystem.service.AuditLogService;
import com.chefsystem.service.ComplianceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.security.CustomerUserDetails;
import org.springframework.security.core.Authentication;
import com.chefsystem.admin.entity.User;
import com.chefsystem.admin.entity.User.Role;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/customer/compliance")
@RequiredArgsConstructor
public class CustomerComplianceController {

    private final ComplianceService complianceService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;
    private final UserRepository userRepository;

    private User getAuthenticatedUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof CustomUserDetails) {
            return ((CustomUserDetails) principal).getUser();
        } else if (principal instanceof CustomerUserDetails) {
            CustomerUserDetails customerDetails = (CustomerUserDetails) principal;
            String email = customerDetails.getUsername(); // This is email

            // Find or create shadow User
            return userRepository.findByEmail(email).orElseGet(() -> {
                User newUser = new User();
                newUser.setEmail(email);
                newUser.setPassword(customerDetails.getCustomer().getPasswordHash()); // Use same hash or dummy
                newUser.setFullName(customerDetails.getCustomer().getFullName());
                newUser.setRole(Role.CUSTOMER);
                newUser.setEnabled(true);
                newUser.setStatus(com.chefsystem.admin.entity.AccountStatus.ACTIVE);
                newUser.setCreatedAt(LocalDateTime.now());
                newUser.setUpdatedAt(LocalDateTime.now());
                return userRepository.save(newUser);
            });
        }
        return null; // Unknown principal type
    }

    /**
     * Show data access page
     */
    @GetMapping("/data-access")
    public String showDataAccessPage(Authentication authentication, Model model) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        List<DataAccessRequest> requests = complianceService.getUserRequests(user);

        model.addAttribute("requests", requests);
        model.addAttribute("requestDTO", new DataAccessRequestDTO());

        return "customer/compliance/data-access";
    }

    /**
     * Submit data access request
     */
    @PostMapping("/data-access/request")
    public String submitDataAccessRequest(Authentication authentication,
            @Valid @ModelAttribute DataAccessRequestDTO requestDTO,
            BindingResult result,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", "Invalid request data");
            return "redirect:/customer/compliance/data-access";
        }

        try {
            DataAccessRequest accessRequest = complianceService.submitDataAccessRequest(user, requestDTO);

            // Log compliance event
            auditLogService.logCompliance(
                    user,
                    "DATA_ACCESS_REQUEST_SUBMITTED",
                    AuditLog.EventStatus.SUCCESS,
                    "User submitted " + accessRequest.getRequestType() + " request",
                    request);

            redirectAttributes.addFlashAttribute("success",
                    "Your request has been submitted and will be processed within 30 days.");

        } catch (Exception e) {
            auditLogService.logCompliance(
                    user,
                    "DATA_ACCESS_REQUEST_FAILED",
                    AuditLog.EventStatus.FAILURE,
                    "Failed to submit request: " + e.getMessage(),
                    request);

            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/customer/compliance/data-access";
    }

    /**
     * Export user data as JSON
     */
    @GetMapping("/data-export")
    public void exportUserData(Authentication authentication,
            HttpServletResponse response,
            HttpServletRequest request) throws IOException {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            response.sendRedirect("/auth/login");
            return;
        }

        try {
            Map<String, Object> userData = complianceService.exportUserData(user);

            // Set response headers
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Content-Disposition",
                    "attachment; filename=my-data-" + user.getId() + ".json");

            // Write JSON to response
            objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(response.getOutputStream(), userData);

            // Log compliance event
            auditLogService.logCompliance(
                    user,
                    "DATA_EXPORTED",
                    AuditLog.EventStatus.SUCCESS,
                    "User exported their personal data",
                    request);

        } catch (Exception e) {
            auditLogService.logCompliance(
                    user,
                    "DATA_EXPORT_FAILED",
                    AuditLog.EventStatus.FAILURE,
                    "Failed to export data: " + e.getMessage(),
                    request);

            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Failed to export data");
        }
    }

    /**
     * Show account deletion page
     */
    @GetMapping("/account-deletion")
    public String showAccountDeletionPage(Authentication authentication, Model model) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        boolean hasPendingDeletion = complianceService.hasPendingDeletionRequest(user);

        model.addAttribute("hasPendingDeletion", hasPendingDeletion);

        return "customer/compliance/account-deletion";
    }

    /**
     * Request account deletion
     */
    @PostMapping("/account-deletion/request")
    public String requestAccountDeletion(Authentication authentication,
            @RequestParam String confirmPassword,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return "redirect:/auth/login";
        }

        try {
            complianceService.processAccountDeletion(user);

            // Log compliance event
            auditLogService.logCompliance(
                    user,
                    "ACCOUNT_DELETION_REQUESTED",
                    AuditLog.EventStatus.SUCCESS,
                    "User requested account deletion",
                    request);

            redirectAttributes.addFlashAttribute("success",
                    "Your account deletion request has been submitted. Your account has been locked and will be deleted within 30 days.");

        } catch (Exception e) {
            auditLogService.logCompliance(
                    user,
                    "ACCOUNT_DELETION_FAILED",
                    AuditLog.EventStatus.FAILURE,
                    "Failed to request deletion: " + e.getMessage(),
                    request);

            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/customer/compliance/account-deletion";
    }

    /**
     * Update consent preferences
     */
    @PostMapping("/consent/update")
    @ResponseBody
    public Map<String, String> updateConsent(Authentication authentication,
            @RequestParam boolean dataProcessing,
            @RequestParam boolean marketing,
            HttpServletRequest request) {
        User user = getAuthenticatedUser(authentication);
        if (user == null) {
            return Map.of("status", "error", "message", "User not logged in");
        }

        try {
            complianceService.updateConsentPreferences(user, dataProcessing, marketing);

            // Log compliance event
            auditLogService.logCompliance(
                    user,
                    "CONSENT_UPDATED",
                    AuditLog.EventStatus.SUCCESS,
                    String.format("Consent updated: dataProcessing=%s, marketing=%s", dataProcessing, marketing),
                    request);

            return Map.of("status", "success", "message", "Consent preferences updated");

        } catch (Exception e) {
            auditLogService.logCompliance(
                    user,
                    "CONSENT_UPDATE_FAILED",
                    AuditLog.EventStatus.FAILURE,
                    "Failed to update consent: " + e.getMessage(),
                    request);

            return Map.of("status", "error", "message", e.getMessage());
        }
    }
}
