package com.commerceflow.payment.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.common.event.PaymentEvent;
import com.commerceflow.common.util.CorrelationIdGenerator;
import com.commerceflow.payment.entity.Payment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Publishes payment outcome events that drive the order saga forward.
 * - payment-success → saga marks the order PAID and emits order-confirmed
 * - payment-failed  → saga cancels the order and releases inventory
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishPaymentSuccess(Payment payment) {
        PaymentEvent payload = PaymentEvent.builder()
                .paymentId(payment.getId())
                .orderId(payment.getOrderId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .provider(payment.getProvider())
                .providerTransactionId(payment.getProviderTxnId())
                .eventTimestamp(Instant.now())
                .build();
        send(EventConstants.TOPIC_PAYMENT_SUCCESS, EventConstants.EVT_PAYMENT_SUCCESS, payment.getOrderId(), payload);
        log.info("Published payment-success: paymentId={}, orderId={}", payment.getId(), payment.getOrderId());
    }

    public void publishPaymentFailed(Payment payment) {
        PaymentEvent payload = PaymentEvent.builder()
                .paymentId(payment.getId())
                .orderId(payment.getOrderId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .provider(payment.getProvider())
                .errorCode(payment.getErrorCode())
                .errorMessage(payment.getErrorMessage())
                .eventTimestamp(Instant.now())
                .build();
        send(EventConstants.TOPIC_PAYMENT_FAILED, EventConstants.EVT_PAYMENT_FAILED, payment.getOrderId(), payload);
        log.warn("Published payment-failed: paymentId={}, orderId={}, code={}",
                payment.getId(), payment.getOrderId(), payment.getErrorCode());
    }

    private void send(String topic, String eventType, Long key, PaymentEvent payload) {
        BaseEvent<PaymentEvent> event = BaseEvent.of(
                eventType,
                "payment-service",
                CorrelationIdGenerator.generate("payment" + key),
                payload
        );
        kafkaTemplate.send(topic, String.valueOf(key), event);
    }
}
