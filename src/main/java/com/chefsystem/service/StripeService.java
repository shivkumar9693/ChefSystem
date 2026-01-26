package com.chefsystem.service;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class StripeService {

    @Value("${stripe.api.secret-key}")
    private String secretKey;

    @PostConstruct
    public void init() {
        Stripe.apiKey = secretKey;
    }

    public PaymentIntent createPaymentIntent(double amount, String currency, String receiptEmail)
            throws StripeException {
        PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setAmount((long) (amount * 100)) // Amount in cents/paise
                .setCurrency(currency)
                .setReceiptEmail(receiptEmail)
                .setDescription("ChefSystem Booking Payment")
                .setAutomaticPaymentMethods(
                        PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                .setEnabled(true)
                                .build())
                .build();

        return PaymentIntent.create(params);
    }

    public PaymentIntent retrievePaymentIntent(String paymentIntentId) throws StripeException {
        return PaymentIntent.retrieve(paymentIntentId);
    }

    public com.stripe.model.Transfer createTransfer(double amount, String currency, String destinationAccountId,
            String description)
            throws StripeException {
        com.stripe.param.TransferCreateParams params = com.stripe.param.TransferCreateParams.builder()
                .setAmount((long) (amount * 100))
                .setCurrency(currency)
                .setDestination(destinationAccountId)
                .setDescription(description)
                .build();

        return com.stripe.model.Transfer.create(params);
    }

    public com.stripe.model.Refund refund(String paymentIntentId, double amount) throws StripeException {
        com.stripe.param.RefundCreateParams params = com.stripe.param.RefundCreateParams.builder()
                .setPaymentIntent(paymentIntentId)
                .setAmount((long) (amount * 100)) // Amount in cents/paise
                .build();
        return com.stripe.model.Refund.create(params);
    }
}
