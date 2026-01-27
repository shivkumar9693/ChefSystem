package com.chefsystem.admin.entity;

import com.chefsystem.entity.Booking;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "disputes")
public class Dispute extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "raised_by_user_id", nullable = true)
    private User raisedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = true)
    private com.chefsystem.entity.Customer customer;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String reason;

    @Column(columnDefinition = "TEXT")
    private String evidenceUrl; // Comma separated URLs or JSON array

    @Enumerated(EnumType.STRING)
    private DisputeStatus status = DisputeStatus.OPEN;

    @Column(columnDefinition = "TEXT")
    private String resolutionNotes;

    // Chef's side of the story
    @Column(columnDefinition = "TEXT")
    private String chefResponse;

    private LocalDateTime chefResponseAt;

    // FR-8.1.13 Reopen
    private boolean reopened = false;

    public enum DisputeStatus {
        OPEN, UNDER_REVIEW, RESOLVED, REJECTED
    }

    // Getters and Setters ...
    public String getChefResponse() {
        return chefResponse;
    }

    public void setChefResponse(String chefResponse) {
        this.chefResponse = chefResponse;
    }

    public LocalDateTime getChefResponseAt() {
        return chefResponseAt;
    }

    public void setChefResponseAt(LocalDateTime chefResponseAt) {
        this.chefResponseAt = chefResponseAt;
    }

    // Getters
    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public User getRaisedBy() {
        return raisedBy;
    }

    public void setRaisedBy(User raisedBy) {
        this.raisedBy = raisedBy;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getEvidenceUrl() {
        return evidenceUrl;
    }

    public void setEvidenceUrl(String evidenceUrl) {
        this.evidenceUrl = evidenceUrl;
    }

    public DisputeStatus getStatus() {
        return status;
    }

    public void setStatus(DisputeStatus status) {
        this.status = status;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }

    public void setResolutionNotes(String resolutionNotes) {
        this.resolutionNotes = resolutionNotes;
    }

    public boolean isReopened() {
        return reopened;
    }

    public void setReopened(boolean reopened) {
        this.reopened = reopened;
    }

    public com.chefsystem.entity.Customer getCustomer() {
        return customer;
    }

    public void setCustomer(com.chefsystem.entity.Customer customer) {
        this.customer = customer;
    }
}
