package com.chefsystem.admin.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "chefs")
public class Chef extends BaseEntity {

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String specialty; // e.g., Italian, Indian
    private String location; // textual location
    private Double latitude;
    private Double longitude;

    @Column(scale = 2)
    private Double rating = 0.0;

    private Integer totalBookings = 0;

    @Column(precision = 10, scale = 2)
    private BigDecimal totalEarnings = BigDecimal.ZERO;

    // Getters and Setters
    @Enumerated(EnumType.STRING)
    private ChefStatus status = ChefStatus.PENDING;

    private Integer experienceYears;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @ElementCollection
    @CollectionTable(name = "chef_skills", joinColumns = @JoinColumn(name = "chef_id"))
    @Column(name = "skill")
    private java.util.List<String> skills = new java.util.ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "chef_documents", joinColumns = @JoinColumn(name = "chef_id"))
    @Column(name = "document_url")
    private java.util.List<String> documentUrls = new java.util.ArrayList<>();

    private String rejectionReason;

    private String suspensionReason;

    private java.time.LocalDateTime suspensionEndDate;

    // Real-time availability
    private boolean online = false;

    // Metrics (aggregated or calculated)
    // Could also just query Bookings/Reviews on the fly, but caching here for list
    // view sort is convenient
    private Integer complaintsCount = 0;
    private Double acceptanceRate = 100.0;
    private Double cancellationRate = 0.0;

    // Getters and Setters
    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public ChefStatus getStatus() {
        return status;
    }

    public void setStatus(ChefStatus status) {
        this.status = status;
    }

    public Integer getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(Integer experienceYears) {
        this.experienceYears = experienceYears;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public java.util.List<String> getSkills() {
        return skills;
    }

    public void setSkills(java.util.List<String> skills) {
        this.skills = skills;
    }

    public java.util.List<String> getDocumentUrls() {
        return documentUrls;
    }

    public void setDocumentUrls(java.util.List<String> documentUrls) {
        this.documentUrls = documentUrls;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }

    public Integer getTotalBookings() {
        return totalBookings;
    }

    public void setTotalBookings(Integer totalBookings) {
        this.totalBookings = totalBookings;
    }

    public BigDecimal getTotalEarnings() {
        return totalEarnings;
    }

    public void setTotalEarnings(BigDecimal totalEarnings) {
        this.totalEarnings = totalEarnings;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public String getSuspensionReason() {
        return suspensionReason;
    }

    public void setSuspensionReason(String suspensionReason) {
        this.suspensionReason = suspensionReason;
    }

    public java.time.LocalDateTime getSuspensionEndDate() {
        return suspensionEndDate;
    }

    public void setSuspensionEndDate(java.time.LocalDateTime suspensionEndDate) {
        this.suspensionEndDate = suspensionEndDate;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public Integer getComplaintsCount() {
        return complaintsCount;
    }

    public void setComplaintsCount(Integer complaintsCount) {
        this.complaintsCount = complaintsCount;
    }

    public Double getAcceptanceRate() {
        return acceptanceRate;
    }

    public void setAcceptanceRate(Double acceptanceRate) {
        this.acceptanceRate = acceptanceRate;
    }

    public Double getCancellationRate() {
        return cancellationRate;
    }

    public void setCancellationRate(Double cancellationRate) {
        this.cancellationRate = cancellationRate;
    }
}
