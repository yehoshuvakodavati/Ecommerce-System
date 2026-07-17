package com.commerceflow.notification.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Consumes order/payment saga events and turns them into user notifications.
 *
 * <ul>
 *   <li>{@code order-confirmed} -> "Your order is confirmed" email</li>
 *   <li>{@code order-cancelled} -> "Your order was cancelled" email</li>
 *   <li>{@code payment-success} -> "Payment received" email</li>
 *   <li>{@code payment-failed} -> "Payment failed" email</li>
 * </ul>
 *
 * Each event's payload is cast to a {@code Map<String,Object>} (the producer
 * sends type-less JSON) and the relevant fields are passed as template variables.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SagaEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(topics = EventConstants.TOPIC_ORDER_CONFIRMED, groupId = "notification-service-group")
    public void onOrderConfirmed(@Payload BaseEvent<?> event) {
        log.info("Received order-confirmed event: {}", event.getEventId());
        try {
            Map<String, Object> payload = castPayload(event);
            Long userId = asLong(payload.get("userId"));
            Map<String, Object> vars = baseVars(userId, payload);
            vars.putIfAbsent("orderNumber", payload.getOrDefault("orderNumber", "?"));
            vars.putIfAbsent("amount", payload.getOrDefault("grandTotal", payload.get("amount")));
            vars.putIfAbsent("currency", payload.getOrDefault("currency", "USD"));
            notificationService.notify("ORDER_CONFIRMED", userId, vars);
        } catch (Exception e) {
            log.error("Error processing order-confirmed event", e);
        }
    }

    @KafkaListener(topics = EventConstants.TOPIC_ORDER_CANCELLED, groupId = "notification-service-group")
    public void onOrderCancelled(@Payload BaseEvent<?> event) {
        log.info("Received order-cancelled event: {}", event.getEventId());
        try {
            Map<String, Object> payload = castPayload(event);
            Long userId = asLong(payload.get("userId"));
            Map<String, Object> vars = baseVars(userId, payload);
            vars.putIfAbsent("orderNumber", payload.getOrDefault("orderNumber", "?"));
            vars.putIfAbsent("reason", payload.getOrDefault("reason", "Order cancelled"));
            notificationService.notify("ORDER_CANCELLED", userId, vars);
        } catch (Exception e) {
            log.error("Error processing order-cancelled event", e);
        }
    }

    @KafkaListener(topics = EventConstants.TOPIC_PAYMENT_SUCCESS, groupId = "notification-service-group")
    public void onPaymentSuccess(@Payload BaseEvent<?> event) {
        log.info("Received payment-success event: {}", event.getEventId());
        try {
            Map<String, Object> payload = castPayload(event);
            Long userId = asLong(payload.get("userId"));
            Map<String, Object> vars = baseVars(userId, payload);
            vars.putIfAbsent("orderNumber", payload.getOrDefault("orderId", "?"));
            vars.putIfAbsent("amount", payload.get("amount"));
            vars.putIfAbsent("currency", payload.getOrDefault("currency", "USD"));
            notificationService.notify("PAYMENT_SUCCESS", userId, vars);
        } catch (Exception e) {
            log.error("Error processing payment-success event", e);
        }
    }

    @KafkaListener(topics = EventConstants.TOPIC_PAYMENT_FAILED, groupId = "notification-service-group")
    public void onPaymentFailed(@Payload BaseEvent<?> event) {
        log.info("Received payment-failed event: {}", event.getEventId());
        try {
            Map<String, Object> payload = castPayload(event);
            Long userId = asLong(payload.get("userId"));
            Map<String, Object> vars = baseVars(userId, payload);
            vars.putIfAbsent("orderNumber", payload.getOrDefault("orderId", "?"));
            vars.putIfAbsent("amount", payload.get("amount"));
            vars.putIfAbsent("currency", payload.getOrDefault("currency", "USD"));
            vars.putIfAbsent("reason", payload.getOrDefault("errorMessage", payload.getOrDefault("errorCode", "Payment failed")));
            notificationService.notify("PAYMENT_FAILED", userId, vars);
        } catch (Exception e) {
            log.error("Error processing payment-failed event", e);
        }
    }

    // ===================== Helpers =====================

    @SuppressWarnings("unchecked")
    private Map<String, Object> castPayload(BaseEvent<?> event) {
        return (Map<String, Object>) event.getPayload();
    }

    private Long asLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).longValue();
        return Long.valueOf(String.valueOf(value));
    }

    /** Common variables every template can use. The firstName is resolved later. */
    private Map<String, Object> baseVars(Long userId, Map<String, Object> payload) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("userId", userId);
        vars.put("firstName", payload.getOrDefault("firstName", "there"));
        return vars;
    }
}
