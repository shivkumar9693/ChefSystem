package com.chefsystem.admin.controller;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.admin.service.AdvancedReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;

@Controller
@RequestMapping("/admin/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminReportController {

    @Autowired
    private AdvancedReportService reportService;

    // FR-11.1.1 Reports Dashboard
    @GetMapping
    public String reportsDashboard() {
        return "admin/reports/dashboard";
    }

    // FR-11.1.2 Revenue Report
    @GetMapping("/revenue")
    public String revenueReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Model model) {

        if (startDate == null)
            startDate = LocalDate.now().minusMonths(1);
        if (endDate == null)
            endDate = LocalDate.now();

        Map<String, Object> report = reportService.generateRevenueReport(startDate, endDate);
        model.addAttribute("report", report);
        return "admin/reports/revenue";
    }

    // FR-11.1.3 Commission Report
    @GetMapping("/commission")
    public String commissionReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Model model) {

        if (startDate == null)
            startDate = LocalDate.now().minusMonths(1);
        if (endDate == null)
            endDate = LocalDate.now();

        Map<String, Object> report = reportService.generateCommissionReport(startDate, endDate);
        model.addAttribute("report", report);
        return "admin/reports/commission";
    }

    // FR-11.1.4 Chef Earnings Report
    @GetMapping("/chef-earnings")
    public String chefEarningsReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long chefId,
            Model model) {

        if (startDate == null)
            startDate = LocalDate.now().minusMonths(1);
        if (endDate == null)
            endDate = LocalDate.now();

        Map<String, Object> report = reportService.generateChefEarningsReport(startDate, endDate, chefId);
        model.addAttribute("report", report);
        return "admin/reports/chef-earnings";
    }

    // FR-11.1.5 User Growth Report
    @GetMapping("/user-growth")
    public String userGrowthReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Model model) {

        if (startDate == null)
            startDate = LocalDate.now().minusMonths(1);
        if (endDate == null)
            endDate = LocalDate.now();

        Map<String, Object> report = reportService.generateUserGrowthReport(startDate, endDate);
        model.addAttribute("report", report);
        return "admin/reports/user-growth";
    }

    // FR-11.1.6 Booking Analytics
    @GetMapping("/booking-analytics")
    public String bookingAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) BookingStatus status,
            Model model) {

        if (startDate == null)
            startDate = LocalDate.now().minusMonths(1);
        if (endDate == null)
            endDate = LocalDate.now();

        Map<String, Object> report = reportService.generateBookingAnalytics(startDate, endDate, status);
        model.addAttribute("report", report);
        return "admin/reports/booking-analytics";
    }

    // FR-11.1.9 Export to CSV
    @GetMapping("/{reportType}/export/csv")
    public void exportCSV(
            @PathVariable String reportType,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long chefId,
            @RequestParam(required = false) BookingStatus status,
            HttpServletResponse response) throws IOException {

        Map<String, Object> reportData = generateReportData(reportType, startDate, endDate, chefId, status);
        reportService.exportToCSV(reportType.toUpperCase(), reportData, response);
    }

    // FR-11.1.10 Export to Excel
    @GetMapping("/{reportType}/export/excel")
    public void exportExcel(
            @PathVariable String reportType,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long chefId,
            @RequestParam(required = false) BookingStatus status,
            HttpServletResponse response) throws IOException {

        Map<String, Object> reportData = generateReportData(reportType, startDate, endDate, chefId, status);
        reportService.exportToExcel(reportType.toUpperCase(), reportData, response);
    }

    private Map<String, Object> generateReportData(String reportType, LocalDate startDate, LocalDate endDate,
            Long chefId, BookingStatus status) {
        switch (reportType.toUpperCase()) {
            case "REVENUE":
                return reportService.generateRevenueReport(startDate, endDate);
            case "COMMISSION":
                return reportService.generateCommissionReport(startDate, endDate);
            case "CHEF-EARNINGS":
            case "CHEF_EARNINGS":
                return reportService.generateChefEarningsReport(startDate, endDate, chefId);
            case "USER-GROWTH":
            case "USER_GROWTH":
                return reportService.generateUserGrowthReport(startDate, endDate);
            case "BOOKING-ANALYTICS":
            case "BOOKING_ANALYTICS":
                return reportService.generateBookingAnalytics(startDate, endDate, status);
            default:
                throw new IllegalArgumentException("Unknown report type: " + reportType);
        }
    }
}
