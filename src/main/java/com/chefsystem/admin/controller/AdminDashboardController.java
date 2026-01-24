package com.chefsystem.admin.controller;

import com.chefsystem.admin.dto.DashboardStatsDTO;
import com.chefsystem.admin.service.DashboardService;
import com.chefsystem.admin.service.ReportService;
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
}
