package com.chefsystem.admin.service;

import com.chefsystem.entity.Customer;
import com.chefsystem.admin.entity.Payment;
import com.chefsystem.admin.entity.Refund;
import com.chefsystem.admin.entity.Dispute;
import java.util.List;
import java.math.BigDecimal;

public interface AdminUserFeaturesService {
    // Customer Management
    List<Customer> getAllCustomers();

    void blockCustomer(Long customerId);

    void unblockCustomer(Long customerId);

    // Transactions & Refunds
    List<Payment> getAllTransactions();

    Refund initiateRefund(Long paymentId, BigDecimal amount, String reason);

    // Disputes
    List<Dispute> getAllDisputes();

    Dispute resolveDispute(Long disputeId, String resolution);
}
