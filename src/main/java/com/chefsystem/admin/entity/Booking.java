package com.chefsystem.admin.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chef_id", nullable = true) // Legacy, making nullable
    private Chef chef;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chef_account_id")
    private com.chefsystem.entity.ChefAccount chefAccount;

    @Enumerated(EnumType.STRING)
    private BookingStatus status;

    private LocalDateTime scheduledDate;

    @Column(nullable = false)
    private String cuisineType;

    @Column(precision = 10, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(precision = 10, scale = 2)
    private BigDecimal adminCommission;

    public enum BookingStatus {
        PENDING, ACCEPTED, CONFIRMED, IN_PROGRESS, COMPLETED, CANCELLED, DISPUTED, REFUNDED
    }

    // Getters and Setters
    public User getCustomer() {
        return customer;
    }

    public void setCustomer(User customer) {
        this.customer = customer;
    }

    public Chef getChef() {
        return chef;
    }

    public void setChef(Chef chef) {
        this.chef = chef;
    }

    public com.chefsystem.entity.ChefAccount getChefAccount() {
        return chefAccount;
    }

    public void setChefAccount(com.chefsystem.entity.ChefAccount chefAccount) {
        this.chefAccount = chefAccount;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public LocalDateTime getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDateTime scheduledDate) {
        this.scheduledDate = scheduledDate;
    }

    public String getCuisineType() {
        return cuisineType;
    }

    public void setCuisineType(String cuisineType) {
        this.cuisineType = cuisineType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getAdminCommission() {
        return adminCommission;
    }

    public void setAdminCommission(BigDecimal adminCommission) {
        this.adminCommission = adminCommission;
    }
}
