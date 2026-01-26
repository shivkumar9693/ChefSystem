package com.chefsystem.admin.controller;

import com.chefsystem.admin.dto.DashboardStatsDTO;
import com.chefsystem.admin.service.DashboardService;
import com.chefsystem.admin.service.ReportService;
import com.chefsystem.entity.DataAccessRequest;
import com.chefsystem.admin.entity.User;
import com.chefsystem.security.AdminUserDetails;
import com.chefsystem.service.ComplianceService;
import com.chefsystem.service.AuditLogService;
import com.chefsystem.entity.AuditLog;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.io.ByteArrayInputStream;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminDashboardController {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private ReportService reportService;

    @GetMapping("/dashboard")
    public String viewDashboard(Model model) {
        DashboardStatsDTO stats = dashboardService.getDashboardStats();
        model.addAttribute("stats", stats);
        return "dashboard"; // Thymeleaf template
    }

    @GetMapping("")
    public String adminRoot() {
        return "redirect:/admin/dashboard";
    }

    @Autowired
    private com.chefsystem.repository.BookingRepository bookingsRepo;

    @Autowired
    private ComplianceService complianceService;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private com.chefsystem.admin.repository.UserRepository userRepository;

    @GetMapping("/analytics")
    public String viewAnalytics(Model model) {
        model.addAttribute("recentBookings", bookingsRepo.findAll());
        return "analytics";
    }

    @GetMapping("/reports/export")
    public ResponseEntity<InputStreamResource> exportReport() {
        ByteArrayInputStream in = reportService.generateBookingReport();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=bookings_report.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.ms-excel"))
                .body(new InputStreamResource(in));
    }

    @GetMapping("/compliance/requests")
    public String listRequests(Model model) {
        List<DataAccessRequest> requests = complianceService.getAllRequests();
        model.addAttribute("requests", requests);
        model.addAttribute("statuses", DataAccessRequest.RequestStatus.values());
        return "admin/compliance/request-list";
    }

    @PostMapping("/compliance/requests/{id}/update")
    public String updateRequest(@PathVariable Long id,
            @RequestParam DataAccessRequest.RequestStatus status,
            @RequestParam String responseDetails,
            @AuthenticationPrincipal AdminUserDetails adminDetails,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {

        try {
            // Fix: Fetch the correct User entity type based on the authenticated admin's
            // email
            String email = adminDetails.getUsername();
            User admin = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Admin user not found in main user repository"));

            DataAccessRequest updated = complianceService.updateRequestStatus(id, status, responseDetails, admin);

            // Log activity
            auditLogService.logCompliance(
                    admin,
                    "DATA_REQUEST_PROCESSED",
                    AuditLog.EventStatus.SUCCESS,
                    String.format("Admin processed %s request #%d: %s", updated.getRequestType(), id, status),
                    request);

            redirectAttributes.addFlashAttribute("successMessage", "Request updated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating request: " + e.getMessage());
        }

        return "redirect:/admin/compliance/requests";
    }
}
