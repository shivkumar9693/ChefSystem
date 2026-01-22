package com.chefsystem.entity;

public enum ChefStatus {
    PENDING_OTP,
    VERIFIED, // OTP Verified, Needs Profile
    PROFILE_COMPLETED, // Profile Done, Needs Doc Verification
    PENDING_APPROVAL, // Docs Uploaded, Waiting Admin
    APPROVED, // Fully Active
    REJECTED,
    BLOCKED
}
