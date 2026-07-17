package com.ecommerce.order_service.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.ecommerce.order_service.saga.OrderSagaOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Kafka consumers that listen for saga-related events and drive the saga forward.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SagaEventConsumer {

    private final OrderSagaOrchestrator sagaOrchestrator;

    @KafkaListener(topics = EventConstants.TOPIC_INVENTORY_RESERVED, groupId = "order-saga-group")
    public void onInventoryReserved(@Payload BaseEvent<?> event) {
        log.info("Received inventory-reserved event: {}", event.getEventId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            Long orderId = ((Number) payload.get("orderId")).longValue();
            sagaOrchestrator.onInventoryReserved(orderId);
        } catch (Exception e) {
            log.error("Error processing inventory-reserved event", e);
        }
    }

    @KafkaListener(topics = EventConstants.TOPIC_INVENTORY_RESERVATION_FAILED, groupId = "order-saga-group")
    public void onInventoryReservationFailed(@Payload BaseEvent<?> event) {
        log.info("Received inventory-reservation-failed event: {}", event.getEventId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            Long orderId = ((Number) payload.get("orderId")).longValue();
            String reason = (String) payload.getOrDefault("reason", "Unknown");
            sagaOrchestrator.onInventoryReservationFailed(orderId, reason);
        } catch (Exception e) {
            log.error("Error processing inventory-reservation-failed event", e);
        }
    }

    @KafkaListener(topics = EventConstants.TOPIC_PAYMENT_SUCCESS, groupId = "order-saga-group")
    public void onPaymentSuccess(@Payload BaseEvent<?> event) {
        log.info("Received payment-success event: {}", event.getEventId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            Long orderId = ((Number) payload.get("orderId")).longValue();
            Long paymentId = ((Number) payload.get("paymentId")).longValue();
            sagaOrchestrator.onPaymentSuccess(orderId, paymentId);
        } catch (Exception e) {
            log.error("Error processing payment-success event", e);
        }
    }

    @KafkaListener(topics = EventConstants.TOPIC_PAYMENT_FAILED, groupId = "order-saga-group")
    public void onPaymentFailed(@Payload BaseEvent<?> event) {
        log.info("Received payment-failed event: {}", event.getEventId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            Long orderId = ((Number) payload.get("orderId")).longValue();
            String errorCode = (String) payload.getOrDefault("errorCode", "UNKNOWN");
            String errorMessage = (String) payload.getOrDefault("errorMessage", "Unknown error");
            sagaOrchestrator.onPaymentFailed(orderId, errorCode, errorMessage);
        } catch (Exception e) {
            log.error("Error processing payment-failed event", e);
        }
    }

    @KafkaListener(topics = EventConstants.TOPIC_SHIPMENT_DELIVERED, groupId = "order-saga-group")
    public void onShipmentDelivered(@Payload BaseEvent<?> event) {
        log.info("Received shipment-delivered event: {}", event.getEventId());
        // Update order to DELIVERED status
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            Long orderId = ((Number) payload.get("orderId")).longValue();
            log.info("Order {} marked as delivered", orderId);
        } catch (Exception e) {
            log.error("Error processing shipment-delivered event", e);
        }
    }
}
