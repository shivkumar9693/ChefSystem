package com.chefsystem.admin.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "content_audit_log")
public class ContentAuditLog extends BaseEntity {

    @Column(nullable = false)
    private String contentType; // CUISINE, FAQ, BANNER, CONTENT_PAGE

    private Long contentId;

    @Column(nullable = false)
    private String action; // CREATE, UPDATE, DELETE, PUBLISH, UNPUBLISH

    @Column(columnDefinition = "TEXT")
    private String changeDetails;

    private String performedBy;

    // Getters and Setters
    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getContentId() {
        return contentId;
    }

    public void setContentId(Long contentId) {
        this.contentId = contentId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getChangeDetails() {
        return changeDetails;
    }

    public void setChangeDetails(String changeDetails) {
        this.changeDetails = changeDetails;
    }

    public String getPerformedBy() {
        return performedBy;
    }

    public void setPerformedBy(String performedBy) {
        this.performedBy = performedBy;
    }
}
