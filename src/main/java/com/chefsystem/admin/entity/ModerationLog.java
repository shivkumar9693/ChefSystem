package com.chefsystem.admin.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "moderation_logs")
public class ModerationLog extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id") // Can be null if review deleted
    private Review review;

    @Column(nullable = false)
    private String action; // HIDE, DELETE, ADJUST_RATING, FLAG

    @Column(nullable = false)
    private String adminUsername;

    @Column(columnDefinition = "TEXT")
    private String reason;

    // Snapshot of review details if deleted
    @Column(columnDefinition = "TEXT")
    private String originalContentSnapshot;

    // Getters and Setters
    public Review getReview() {
        return review;
    }

    public void setReview(Review review) {
        this.review = review;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getAdminUsername() {
        return adminUsername;
    }

    public void setAdminUsername(String adminUsername) {
        this.adminUsername = adminUsername;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getOriginalContentSnapshot() {
        return originalContentSnapshot;
    }

    public void setOriginalContentSnapshot(String originalContentSnapshot) {
        this.originalContentSnapshot = originalContentSnapshot;
    }
}
