package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.*;
import com.chefsystem.admin.repository.*;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.security.AdminUserDetails;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpServletResponse;
import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class AdvancedReportService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private PayoutRepository payoutRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ReportAuditLogRepository auditLogRepository;

    // FR-11.1.2 Revenue Report
    public Map<String, Object> generateRevenueReport(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> report = new HashMap<>();

        List<Payment> payments = paymentRepository.findAll().stream()
                .filter(p -> isWithinDateRange(p.getCreatedAt(), startDate, endDate))
                .collect(Collectors.toList());

        BigDecimal totalRevenue = payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        report.put("totalRevenue", totalRevenue);
        report.put("paymentCount", payments.size());
        report.put("payments", payments);
        report.put("startDate", startDate);
        report.put("endDate", endDate);

        logReportGeneration("REVENUE", "GENERATE", null, payments.size());
        return report;
    }

    // FR-11.1.3 Commission Report
    public Map<String, Object> generateCommissionReport(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> report = new HashMap<>();

        // Calculate commission from payouts (booking amount - payout amount =
        // commission)
        List<Payout> payouts = payoutRepository.findAll().stream()
                .filter(p -> isWithinDateRange(p.getCreatedAt(), startDate, endDate))
                .collect(Collectors.toList());

        BigDecimal totalCommission = payouts.stream()
                .map(p -> p.getBooking().getTotalAmount().subtract(p.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        report.put("totalCommission", totalCommission);
        report.put("payoutCount", payouts.size());
        report.put("payouts", payouts);
        report.put("startDate", startDate);
        report.put("endDate", endDate);

        logReportGeneration("COMMISSION", "GENERATE", null, payouts.size());
        return report;
    }

    // FR-11.1.4 Chef Earnings Report
    public Map<String, Object> generateChefEarningsReport(LocalDate startDate, LocalDate endDate, Long chefId) {
        Map<String, Object> report = new HashMap<>();

        List<Payout> payouts = payoutRepository.findAll().stream()
                .filter(p -> chefId == null || p.getChef().getId().equals(chefId))
                .filter(p -> isWithinDateRange(p.getCreatedAt(), startDate, endDate))
                .collect(Collectors.toList());

        BigDecimal totalEarnings = payouts.stream()
                .map(Payout::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        report.put("totalEarnings", totalEarnings);
        report.put("payoutCount", payouts.size());
        report.put("payouts", payouts);
        report.put("startDate", startDate);
        report.put("endDate", endDate);
        report.put("chefId", chefId);

        logReportGeneration("CHEF_EARNINGS", "GENERATE", null, payouts.size());
        return report;
    }

    // FR-11.1.5 User Growth Report
    public Map<String, Object> generateUserGrowthReport(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> report = new HashMap<>();

        List<User> users = userRepository.findAll().stream()
                .filter(u -> isWithinDateRange(u.getCreatedAt(), startDate, endDate))
                .collect(Collectors.toList());

        long customerCount = users.stream().filter(u -> u.getRole() == User.Role.CUSTOMER).count();
        long chefCount = users.stream().filter(u -> u.getRole() == User.Role.CHEF).count();

        report.put("totalUsers", users.size());
        report.put("customerCount", customerCount);
        report.put("chefCount", chefCount);
        report.put("users", users);
        report.put("startDate", startDate);
        report.put("endDate", endDate);

        logReportGeneration("USER_GROWTH", "GENERATE", null, users.size());
        return report;
    }

    // FR-11.1.6 Booking Analytics
    public Map<String, Object> generateBookingAnalytics(LocalDate startDate, LocalDate endDate,
            BookingStatus status) {
        Map<String, Object> report = new HashMap<>();

        List<Booking> bookings = bookingRepository.findAll().stream()
                .filter(b -> status == null || b.getStatus() == status)
                .filter(b -> isWithinDateRange(b.getCreatedAt(), startDate, endDate))
                .collect(Collectors.toList());

        Map<BookingStatus, Long> statusDistribution = bookings.stream()
                .collect(Collectors.groupingBy(Booking::getStatus, Collectors.counting()));

        report.put("totalBookings", bookings.size());
        report.put("statusDistribution", statusDistribution);
        report.put("bookings", bookings);
        report.put("startDate", startDate);
        report.put("endDate", endDate);
        report.put("status", status);

        logReportGeneration("BOOKING_ANALYTICS", "GENERATE", null, bookings.size());
        return report;
    }

    // FR-11.1.9 Export to CSV
    public void exportToCSV(String reportType, Map<String, Object> reportData, HttpServletResponse response)
            throws IOException {
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + reportType + "_report.csv\"");

        PrintWriter writer = response.getWriter();

        switch (reportType) {
            case "REVENUE":
                exportRevenueToCSV(reportData, writer);
                break;
            case "COMMISSION":
                exportCommissionToCSV(reportData, writer);
                break;
            case "CHEF_EARNINGS":
                exportChefEarningsToCSV(reportData, writer);
                break;
            case "USER_GROWTH":
                exportUserGrowthToCSV(reportData, writer);
                break;
            case "BOOKING_ANALYTICS":
                exportBookingAnalyticsToCSV(reportData, writer);
                break;
        }

        writer.flush();
        logReportGeneration(reportType, "EXPORT", "CSV", 0);
    }

    // FR-11.1.10 Export to Excel
    public void exportToExcel(String reportType, Map<String, Object> reportData, HttpServletResponse response)
            throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + reportType + "_report.xlsx\"");

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet(reportType + " Report");

        switch (reportType) {
            case "REVENUE":
                exportRevenueToExcel(reportData, sheet);
                break;
            case "COMMISSION":
                exportCommissionToExcel(reportData, sheet);
                break;
            case "CHEF_EARNINGS":
                exportChefEarningsToExcel(reportData, sheet);
                break;
            case "USER_GROWTH":
                exportUserGrowthToExcel(reportData, sheet);
                break;
            case "BOOKING_ANALYTICS":
                exportBookingAnalyticsToExcel(reportData, sheet);
                break;
        }

        workbook.write(response.getOutputStream());
        workbook.close();
        logReportGeneration(reportType, "EXPORT", "EXCEL", 0);
    }

    // CSV Export Helpers
    private void exportRevenueToCSV(Map<String, Object> data, PrintWriter writer) {
        writer.println("Date,Payment ID,Amount,Status");
        @SuppressWarnings("unchecked")
        List<Payment> payments = (List<Payment>) data.get("payments");
        for (Payment p : payments) {
            writer.println(String.format("%s,%d,%s,%s",
                    p.getCreatedAt(), p.getId(), p.getAmount(), p.getStatus()));
        }
    }

    private void exportCommissionToCSV(Map<String, Object> data, PrintWriter writer) {
        writer.println("Date,Chef Name,Booking Amount,Payout Amount,Commission");
        @SuppressWarnings("unchecked")
        List<Payout> payouts = (List<Payout>) data.get("payouts");
        for (Payout p : payouts) {
            BigDecimal commission = p.getBooking().getTotalAmount().subtract(p.getAmount());
            writer.println(String.format("%s,%s,%s,%s,%s",
                    p.getCreatedAt(), p.getChef().getFullName(),
                    p.getBooking().getTotalAmount(), p.getAmount(), commission));
        }
    }

    private void exportChefEarningsToCSV(Map<String, Object> data, PrintWriter writer) {
        writer.println("Date,Chef Name,Booking Amount,Payout Amount,Status");
        @SuppressWarnings("unchecked")
        List<Payout> payouts = (List<Payout>) data.get("payouts");
        for (Payout p : payouts) {
            writer.println(String.format("%s,%s,%s,%s,%s",
                    p.getCreatedAt(), p.getChef().getFullName(),
                    p.getBooking().getTotalAmount(), p.getAmount(), p.getStatus()));
        }
    }

    private void exportUserGrowthToCSV(Map<String, Object> data, PrintWriter writer) {
        writer.println("Date,Name,Email,Role");
        @SuppressWarnings("unchecked")
        List<User> users = (List<User>) data.get("users");
        for (User u : users) {
            writer.println(String.format("%s,%s,%s,%s",
                    u.getCreatedAt(), u.getFullName(), u.getEmail(), u.getRole()));
        }
    }

    private void exportBookingAnalyticsToCSV(Map<String, Object> data, PrintWriter writer) {
        writer.println("Date,Booking ID,User,Chef,Amount,Status");
        @SuppressWarnings("unchecked")
        List<Booking> bookings = (List<Booking>) data.get("bookings");
        for (Booking b : bookings) {
            writer.println(String.format("%s,%d,%s,%s,%s,%s",
                    b.getCreatedAt(), b.getId(), b.getCustomer().getFullName(),
                    b.getChef().getFullName(), b.getTotalAmount(), b.getStatus()));
        }
    }

    // Excel Export Helpers
    private void exportRevenueToExcel(Map<String, Object> data, Sheet sheet) {
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("Date");
        headerRow.createCell(1).setCellValue("Payment ID");
        headerRow.createCell(2).setCellValue("Amount");
        headerRow.createCell(3).setCellValue("Status");

        @SuppressWarnings("unchecked")
        List<Payment> payments = (List<Payment>) data.get("payments");
        int rowNum = 1;
        for (Payment p : payments) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(p.getCreatedAt().toString());
            row.createCell(1).setCellValue(p.getId());
            row.createCell(2).setCellValue(p.getAmount().doubleValue());
            row.createCell(3).setCellValue(p.getStatus());
        }
    }

    private void exportCommissionToExcel(Map<String, Object> data, Sheet sheet) {
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("Date");
        headerRow.createCell(1).setCellValue("Chef Name");
        headerRow.createCell(2).setCellValue("Booking Amount");
        headerRow.createCell(3).setCellValue("Payout Amount");
        headerRow.createCell(4).setCellValue("Commission");

        @SuppressWarnings("unchecked")
        List<Payout> payouts = (List<Payout>) data.get("payouts");
        int rowNum = 1;
        for (Payout p : payouts) {
            BigDecimal commission = p.getBooking().getTotalAmount().subtract(p.getAmount());
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(p.getCreatedAt().toString());
            row.createCell(1).setCellValue(p.getChef().getFullName());
            row.createCell(2).setCellValue(p.getBooking().getTotalAmount().doubleValue());
            row.createCell(3).setCellValue(p.getAmount().doubleValue());
            row.createCell(4).setCellValue(commission.doubleValue());
        }
    }

    private void exportChefEarningsToExcel(Map<String, Object> data, Sheet sheet) {
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("Date");
        headerRow.createCell(1).setCellValue("Chef Name");
        headerRow.createCell(2).setCellValue("Booking Amount");
        headerRow.createCell(3).setCellValue("Payout Amount");
        headerRow.createCell(4).setCellValue("Status");

        @SuppressWarnings("unchecked")
        List<Payout> payouts = (List<Payout>) data.get("payouts");
        int rowNum = 1;
        for (Payout p : payouts) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(p.getCreatedAt().toString());
            row.createCell(1).setCellValue(p.getChef().getFullName());
            row.createCell(2).setCellValue(p.getBooking().getTotalAmount().doubleValue());
            row.createCell(3).setCellValue(p.getAmount().doubleValue());
            row.createCell(4).setCellValue(p.getStatus().toString());
        }
    }

    private void exportUserGrowthToExcel(Map<String, Object> data, Sheet sheet) {
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("Date");
        headerRow.createCell(1).setCellValue("Name");
        headerRow.createCell(2).setCellValue("Email");
        headerRow.createCell(3).setCellValue("Role");

        @SuppressWarnings("unchecked")
        List<User> users = (List<User>) data.get("users");
        int rowNum = 1;
        for (User u : users) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(u.getCreatedAt().toString());
            row.createCell(1).setCellValue(u.getFullName());
            row.createCell(2).setCellValue(u.getEmail());
            row.createCell(3).setCellValue(u.getRole().toString());
        }
    }

    private void exportBookingAnalyticsToExcel(Map<String, Object> data, Sheet sheet) {
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("Date");
        headerRow.createCell(1).setCellValue("Booking ID");
        headerRow.createCell(2).setCellValue("User");
        headerRow.createCell(3).setCellValue("Chef");
        headerRow.createCell(4).setCellValue("Amount");
        headerRow.createCell(5).setCellValue("Status");

        @SuppressWarnings("unchecked")
        List<Booking> bookings = (List<Booking>) data.get("bookings");
        int rowNum = 1;
        for (Booking b : bookings) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(b.getCreatedAt().toString());
            row.createCell(1).setCellValue(b.getId());
            row.createCell(2).setCellValue(b.getCustomer().getFullName());
            row.createCell(3).setCellValue(b.getChef().getFullName());
            row.createCell(4).setCellValue(b.getTotalAmount().doubleValue());
            row.createCell(5).setCellValue(b.getStatus().toString());
        }
    }

    // Helper methods
    private boolean isWithinDateRange(LocalDateTime dateTime, LocalDate startDate, LocalDate endDate) {
        if (dateTime == null)
            return false;
        LocalDate date = dateTime.toLocalDate();
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    private void logReportGeneration(String reportType, String action, String format, int recordCount) {
        ReportAuditLog log = new ReportAuditLog();
        log.setReportType(reportType);
        log.setAction(action);
        log.setExportFormat(format);
        log.setRecordCount(recordCount);
        log.setGeneratedBy(getCurrentUsername());
        auditLogRepository.save(log);
    }

    private String getCurrentUsername() {
        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof AdminUserDetails) {
                return ((AdminUserDetails) principal).getUsername();
            }
        } catch (Exception e) {
            // Ignore
        }
        return "System";
    }
}
