package com.chefsystem.admin.service.impl;

import com.chefsystem.admin.entity.Payment;
import com.chefsystem.admin.entity.Refund;
import com.chefsystem.admin.entity.UserAuditLog;
import com.chefsystem.admin.repository.PaymentRepository;
import com.chefsystem.admin.repository.RefundRepository;
import com.chefsystem.admin.repository.UserAuditLogRepository;
import com.chefsystem.admin.service.AdminUserFeaturesService;
import com.chefsystem.entity.Customer;
import com.chefsystem.entity.CustomerStatus;
import com.chefsystem.admin.entity.Dispute;
import com.chefsystem.repository.CustomerRepository;
import com.chefsystem.admin.repository.DisputeRepository;
import com.chefsystem.service.RazorpayService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminUserFeaturesServiceImpl implements AdminUserFeaturesService {

    private final CustomerRepository customerRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final DisputeRepository disputeRepository;
    private final UserAuditLogRepository userAuditLogRepository;
    private final RazorpayService razorpayService;

    @Override
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @Override
    @Transactional
    public void blockCustomer(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));
        customer.setStatus(CustomerStatus.SUSPENDED);
        customerRepository.save(customer);
        logAction(customer.getEmail(), "BLOCK", "Customer blocked by admin");
    }

    @Override
    @Transactional
    public void unblockCustomer(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));
        customer.setStatus(CustomerStatus.ACTIVE);
        customerRepository.save(customer);
        logAction(customer.getEmail(), "UNBLOCK", "Customer unblocked by admin");
    }

    @Override
    public List<Payment> getAllTransactions() {
        return paymentRepository.findAll();
    }

    @Override
    @Transactional
    public Refund initiateRefund(Long paymentId, BigDecimal amount, String reason) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        try {
            // Call Razorpay
            com.razorpay.Refund rzpRefund = razorpayService.refund(payment.getRazorpayPaymentId(),
                    amount.doubleValue());

            // Save Refund
            Refund refund = new Refund();
            refund.setPayment(payment);
            refund.setAmount(amount);
            refund.setRazorpayRefundId(rzpRefund.get("id"));
            refund.setStatus(rzpRefund.get("status"));
            refund.setReason(reason);
            refundRepository.save(refund);

            // Update Payment Status
            payment.setStatus("REFUNDED");
            paymentRepository.save(payment);

            return refund;
        } catch (Exception e) {
            throw new RuntimeException("Refund failed: " + e.getMessage());
        }
    }

    @Override
    public List<Dispute> getAllDisputes() {
        return disputeRepository.findAll();
    }

    @Override
    @Transactional
    public Dispute resolveDispute(Long disputeId, String resolution) {
        Dispute dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new RuntimeException("Dispute not found"));
        dispute.setResolutionNotes(resolution);
        dispute.setStatus(Dispute.DisputeStatus.RESOLVED);
        return disputeRepository.save(dispute);
    }

    private void logAction(String email, String action, String details) {
        try {
            UserAuditLog log = new UserAuditLog();
            log.setTargetUserEmail(email);
            log.setAction(action);
            log.setDetails(details);
            userAuditLogRepository.save(log);
        } catch (Exception e) {
            // Check logs
        }
    }
}
