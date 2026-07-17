package com.commerceflow.payment.provider;

/**
 * Result of attempting to authorize a payment with an external provider.
 */
public record ProviderResult(boolean success, String providerTxnId, String errorCode, String errorMessage) {

    public static ProviderResult success(String txnId) {
        return new ProviderResult(true, txnId, null, null);
    }

    public static ProviderResult failure(String code, String message) {
        return new ProviderResult(false, null, code, message);
    }
}
