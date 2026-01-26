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
import com.chefsystem.service.StripeService;
import com.chefsystem.service.MailService;
import com.chefsystem.service.NotificationService;
import com.chefsystem.entity.NotificationType;
import com.chefsystem.entity.ChefAccount; // Explicit Import
import com.chefsystem.entity.ChefTransaction;
import com.chefsystem.repository.ChefTransactionRepository;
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
    private final StripeService stripeService;
    private final MailService mailService;
    private final NotificationService notificationService;
    private final ChefTransactionRepository chefTransactionRepository;
    private final com.chefsystem.admin.repository.UserRepository userRepository;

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

        // Sync to Core User
        userRepository.findByEmail(customer.getEmail()).ifPresent(user -> {
            user.setEnabled(false);
            user.setAccountLocked(true);
            user.setStatus(com.chefsystem.admin.entity.AccountStatus.SUSPENDED);
            userRepository.save(user);
        });

        logAction(customer.getEmail(), "BLOCK", "Customer blocked by admin");
    }

    @Override
    @Transactional
    public void unblockCustomer(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));
        customer.setStatus(CustomerStatus.ACTIVE);
        customerRepository.save(customer);

        // Sync to Core User
        userRepository.findByEmail(customer.getEmail()).ifPresent(user -> {
            user.setEnabled(true);
            user.setAccountLocked(false);
            user.setStatus(com.chefsystem.admin.entity.AccountStatus.ACTIVE);
            userRepository.save(user);
        });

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
            String rzpPaymentId = payment.getRazorpayPaymentId();
            String stripePaymentId = payment.getStripePaymentIntentId();
            String gatewayRefundId = "REF_MANUAL_" + System.currentTimeMillis();
            String refundStatus = "processed";

            // 1. Try Razorpay Refund
            boolean refundAttempted = false;
            if (rzpPaymentId != null && !rzpPaymentId.trim().isEmpty() && !rzpPaymentId.startsWith("pay_test_dummy")) {
                try {
                    com.razorpay.Refund rzpRefund = razorpayService.refund(rzpPaymentId, amount.doubleValue());
                    gatewayRefundId = rzpRefund.get("id");
                    refundStatus = rzpRefund.get("status");
                    refundAttempted = true;
                } catch (Exception e) {
                    System.err.println("Razorpay Gateway Error (Ignored, trying other methods): " + e.getMessage());
                    // Don't mark as attempted, allowing fall-through if logic permits, though
                    // usually one payment = one gateway.
                    // If we want to support fallback to Stripe (unlikely for same payment), we
                    // continue.
                }
            }

            // 2. Try Stripe Refund (If Razorpay didn't succeed or wasn't applicable)
            if (!refundAttempted && stripePaymentId != null && !stripePaymentId.trim().isEmpty()) {
                try {
                    com.stripe.model.Refund stripeRefund = stripeService.refund(stripePaymentId, amount.doubleValue());
                    gatewayRefundId = stripeRefund.getId();
                    refundStatus = stripeRefund.getStatus();
                    refundAttempted = true;
                } catch (Exception e) {
                    System.err.println("Stripe Gateway Error (Ignored for Demo Flow): " + e.getMessage());
                }
            }

            if (!refundAttempted) {
                System.out.println("No successful Gateway usage (Razorpay/Stripe). Proceeding with internal refund.");
            }

            // Save Refund
            Refund refund = new Refund();
            refund.setPayment(payment);
            refund.setAmount(amount);
            refund.setRazorpayRefundId(gatewayRefundId);
            refund.setStatus(refundStatus);
            refund.setReason(reason);
            refundRepository.save(refund);

            // Update Payment Status
            payment.setStatus("REFUNDED");
            paymentRepository.save(payment);

            // Notify Customer
            try {
                System.out.println("Attempting to notify customer...");
                if (payment.getBooking() != null && payment.getBooking().getCustomer() != null) {
                    Customer customer = payment.getBooking().getCustomer();
                    String email = customer.getEmail();
                    String notificationMessage = String.format(
                            "A refund of %s %.2f has been initiated for Booking #%s.",
                            payment.getCurrency(), amount, payment.getBooking().getId());

                    // In-App Notification
                    notificationService.sendNotification(
                            email,
                            NotificationType.SYSTEM,
                            "Refund Initiated",
                            notificationMessage,
                            "/customer/bookings/" + payment.getBooking().getId());

                    // Email Notification
                    mailService.send(
                            email,
                            "Refund Processed | ChefSystem",
                            String.format(
                                    "Hello %s,\n\n%s\n\nReason: %s\n\nThe amount should reflect in your account within 5-7 working days.\n\nBest Regards,\nChefSystem Team",
                                    customer.getFullName(), notificationMessage, reason));
                }
            } catch (Exception ex) {
                // Log notification failure but don't fail the transaction
                System.err.println("Failed to send refund notification: " + ex.getMessage());
            }

            // Deduct from Chef and Notify
            try {
                if (payment.getBooking() != null && payment.getBooking().getChef() != null) {
                    ChefAccount chef = payment.getBooking().getChef();

                    // Create Debit Transaction
                    ChefTransaction debit = new ChefTransaction();
                    debit.setChef(chef);
                    debit.setBooking(payment.getBooking());
                    debit.setType(ChefTransaction.TransactionType.DEBIT);
                    debit.setAmount(amount);
                    debit.setDescription("Refund deduction for Booking #" + payment.getBooking().getId());
                    debit.setStatus(ChefTransaction.TransactionStatus.COMPLETED);
                    debit.setTransactionReference("REF-" + refund.getId());
                    chefTransactionRepository.save(debit);

                    // Notify Chef
                    String chefMsg = String.format(
                            "A refund of %s %.2f has been processed for Booking #%s. This amount has been deducted from your account.",
                            payment.getCurrency(), amount, payment.getBooking().getId());

                    notificationService.sendNotification(
                            chef.getEmail(),
                            NotificationType.FINANCIAL,
                            "Refund Deduction",
                            chefMsg,
                            "/chef/earnings"); // Assuming earnings page exists

                    mailService.send(
                            chef.getEmail(),
                            "Refund Deduction Alert | ChefSystem",
                            String.format("Hello Chef %s,\n\n%s\n\nReason: %s\n\nBest Regards,\nChefSystem Team",
                                    chef.getFullName(), chefMsg, reason));
                }
            } catch (Exception ex) {
                System.err.println("Failed to process chef deduction: " + ex.getMessage());
            }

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
