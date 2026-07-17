package com.commerceflow.payment.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Consumes {@code payment-requested} events from the order saga and drives
 * payment processing. The outcome (success/failure) is published back to
 * the topics the order saga listens on.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentConsumer {

    private final PaymentService paymentService;

    @KafkaListener(topics = EventConstants.TOPIC_PAYMENT_REQUESTED, groupId = "payment-service-group")
    public void onPaymentRequested(@Payload BaseEvent<?> event) {
        log.info("Received payment-requested event: {}", event.getEventId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            Long orderId = ((Number) payload.get("orderId")).longValue();
            Long userId = payload.get("userId") != null ? ((Number) payload.get("userId")).longValue() : null;
            BigDecimal amount = new BigDecimal(String.valueOf(payload.get("amount")));
            String currency = (String) payload.getOrDefault("currency", "USD");
            paymentService.processPaymentRequest(orderId, userId, amount, currency);
        } catch (Exception e) {
            log.error("Error processing payment-requested event", e);
        }
    }
}
