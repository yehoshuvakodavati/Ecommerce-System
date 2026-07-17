package com.commerceflow.payment.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Portfolio mock of an external payment processor.
 * Authorizes a configurable fraction of attempts; real integrations would
 * replace this bean with a Stripe/PayPay impl of {@link PaymentProvider}.
 */
@Slf4j
@Component
public class MockPaymentProvider implements PaymentProvider {

    private final double successRate;
    private final String providerName;

    public MockPaymentProvider(@Value("${app.payment.mock.success-rate:0.9}") double successRate,
                               @Value("${app.payment.mock.provider-name:MOCK}") String providerName) {
        this.successRate = successRate;
        this.providerName = providerName;
    }

    @Override
    public ProviderResult authorize(Long paymentId, BigDecimal amount, String currency) {
        log.info("Mock authorize: paymentId={}, amount={} {}", paymentId, amount, currency);
        // Simulate provider latency briefly
        try {
            Thread.sleep(150);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (Math.random() < successRate) {
            String txnId = "MOCK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
            log.info("Mock authorize SUCCESS: paymentId={}, txnId={}", paymentId, txnId);
            return ProviderResult.success(txnId);
        }
        log.warn("Mock authorize FAILURE: paymentId={}", paymentId);
        return ProviderResult.failure("CARD_DECLINED", "The card was declined by the mock provider");
    }

    public String getProviderName() {
        return providerName;
    }
}
