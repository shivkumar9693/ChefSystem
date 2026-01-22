package com.chefsystem.admin.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "report_schedules")
public class ReportSchedule extends BaseEntity {

    @Column(nullable = false)
    private String reportType; // REVENUE, COMMISSION, CHEF_EARNINGS, USER_GROWTH, BOOKING_ANALYTICS

    @Column(nullable = false)
    private String frequency; // DAILY, WEEKLY, MONTHLY

    @Column(nullable = false)
    private String deliveryEmail;

    @Enumerated(EnumType.STRING)
    private ExportFormat format = ExportFormat.EXCEL;

    private boolean active = true;

    private LocalDateTime lastGenerated;
    private LocalDateTime nextScheduled;

    public enum ExportFormat {
        CSV, EXCEL, PDF
    }

    // Getters and Setters
    public String getReportType() {
        return reportType;
    }

    public void setReportType(String reportType) {
        this.reportType = reportType;
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    public String getDeliveryEmail() {
        return deliveryEmail;
    }

    public void setDeliveryEmail(String deliveryEmail) {
        this.deliveryEmail = deliveryEmail;
    }

    public ExportFormat getFormat() {
        return format;
    }

    public void setFormat(ExportFormat format) {
        this.format = format;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getLastGenerated() {
        return lastGenerated;
    }

    public void setLastGenerated(LocalDateTime lastGenerated) {
        this.lastGenerated = lastGenerated;
    }

    public LocalDateTime getNextScheduled() {
        return nextScheduled;
    }

    public void setNextScheduled(LocalDateTime nextScheduled) {
        this.nextScheduled = nextScheduled;
    }
}
