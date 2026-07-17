package com.commerceflow.common.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payload for payment-related Kafka events.
 * Used for: payment-requested, payment-success, payment-failed, payment-refunded.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentEvent {

    private Long paymentId;
    private Long orderId;
    private Long userId;
    private BigDecimal amount;
    private String currency;
    private String paymentMethod;
    private Long paymentMethodId;

    // Success fields
    private String provider;
    private String providerTransactionId;

    // Failure fields
    private String errorCode;
    private String errorMessage;
    private String declineCode;

    // Refund fields
    private Long refundId;
    private String refundReason;
    private String providerRefundId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant eventTimestamp;
}
