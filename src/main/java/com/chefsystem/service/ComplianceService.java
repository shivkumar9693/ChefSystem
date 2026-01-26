package com.chefsystem.service;

import com.chefsystem.dto.DataAccessRequestDTO;
import com.chefsystem.entity.DataAccessRequest;
import com.chefsystem.admin.entity.User;

import java.util.List;
import java.util.Map;

/**
 * Service for GDPR/CCPA compliance operations
 */
public interface ComplianceService {

    /**
     * Submit a data access request (FR-11.2.2)
     */
    DataAccessRequest submitDataAccessRequest(User user, DataAccessRequestDTO requestDTO);

    /**
     * Get all data access requests for a user
     */
    List<DataAccessRequest> getUserRequests(User user);

    /**
     * Export user data in JSON format (FR-11.2.2 - ACCESS)
     */
    Map<String, Object> exportUserData(User user);

    /**
     * Process account deletion request (FR-11.2.2 - DELETION)
     */
    void processAccountDeletion(User user);

    /**
     * Update user consent preferences
     */
    void updateConsentPreferences(User user, boolean dataProcessing, boolean marketing);

    /**
     * Check if user has pending deletion request
     */
    boolean hasPendingDeletionRequest(User user);

    /**
     * Admin: Get all data requests (FR-11.2.2)
     */
    List<DataAccessRequest> getAllRequests();

    /**
     * Admin: Update request status
     */
    DataAccessRequest updateRequestStatus(Long requestId, DataAccessRequest.RequestStatus status,
            String responseDetails, User admin);

    /**
     * Admin: Get request by ID
     */
    DataAccessRequest getRequestById(Long id);
}
