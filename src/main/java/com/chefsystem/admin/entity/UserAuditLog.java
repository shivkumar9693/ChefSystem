package com.chefsystem.admin.entity;

import com.chefsystem.entity.AdminUser;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_audit_logs")
public class UserAuditLog extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "admin_user_id") // Optional if system action
    private AdminUser performedBy; // If available, otherwise assume System or check auth context

    @Column(nullable = false)
    private String action; // e.g. SUSPEND, BLOCK, REACTIVATE

    @Column(nullable = false)
    private String targetUserEmail;

    @Column(columnDefinition = "TEXT")
    private String details;

    // Getters and Setters
    public AdminUser getPerformedBy() {
        return performedBy;
    }

    public void setPerformedBy(AdminUser performedBy) {
        this.performedBy = performedBy;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTargetUserEmail() {
        return targetUserEmail;
    }

    public void setTargetUserEmail(String targetUserEmail) {
        this.targetUserEmail = targetUserEmail;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }
}
