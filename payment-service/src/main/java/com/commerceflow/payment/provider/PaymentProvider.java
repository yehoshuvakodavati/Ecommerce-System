package com.commerceflow.payment.provider;

import java.math.BigDecimal;

/**
 * Abstraction over an external payment processor (Stripe, PayPal, etc.).
 * The mock implementation simulates authorization for local development;
 * a real implementation would call the provider's SDK.
 */
public interface PaymentProvider {

    /**
     * Attempt to authorize a charge of {@code amount} in {@code currency}.
     */
    ProviderResult authorize(Long paymentId, BigDecimal amount, String currency);
}
