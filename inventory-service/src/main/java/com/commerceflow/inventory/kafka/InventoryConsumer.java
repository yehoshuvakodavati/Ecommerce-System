package com.commerceflow.inventory.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.inventory.dto.ReserveStockRequest;
import com.commerceflow.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Kafka consumers that drive the inventory leg of the order saga.
 *
 * <p>Flow:
 * <ul>
 *   <li>{@code order-created} → reserve stock for each line item. On success the
 *       service emits {@code inventory-reserved}; on failure it emits
 *       {@code inventory-reservation-failed} and the order saga compensates.</li>
 *   <li>{@code order-cancelled} → release the held reservation.</li>
 *   <li>{@code order-confirmed} → permanently deduct the reserved stock
 *       (payment succeeded; the order is now PAID).</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryConsumer {

    private final InventoryService inventoryService;

    @KafkaListener(topics = EventConstants.TOPIC_ORDER_CREATED, groupId = "inventory-service-group")
    public void onOrderCreated(@Payload BaseEvent<?> event) {
        log.info("Received order-created event: {}", event.getEventId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            Long orderId = ((Number) payload.get("orderId")).longValue();
            List<Map<String, Object>> items = (List<Map<String, Object>>) payload.get("items");

            ReserveStockRequest request = new ReserveStockRequest();
            request.setOrderId(orderId);
            request.setItems(items.stream().map(i -> ReserveStockRequest.ReserveItemRequest.builder()
                    .productId(((Number) i.get("productId")).longValue())
                    .variantId(i.get("variantId") != null ? ((Number) i.get("variantId")).longValue() : null)
                    .sku((String) i.get("sku"))
                    .quantity(((Number) i.get("quantity")).intValue())
                    .build()).toList());

            inventoryService.reserveStock(request);
        } catch (Exception e) {
            log.error("Error processing order-created event", e);
        }
    }

    @KafkaListener(topics = EventConstants.TOPIC_ORDER_CANCELLED, groupId = "inventory-service-group")
    public void onOrderCancelled(@Payload BaseEvent<?> event) {
        log.info("Received order-cancelled event: {}", event.getEventId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            Long orderId = ((Number) payload.get("orderId")).longValue();
            inventoryService.releaseReservation(orderId);
        } catch (Exception e) {
            log.error("Error processing order-cancelled event", e);
        }
    }

    @KafkaListener(topics = EventConstants.TOPIC_ORDER_CONFIRMED, groupId = "inventory-service-group")
    public void onOrderConfirmed(@Payload BaseEvent<?> event) {
        log.info("Received order-confirmed event: {}", event.getEventId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            Long orderId = ((Number) payload.get("orderId")).longValue();
            inventoryService.confirmReservation(orderId);
        } catch (Exception e) {
            log.error("Error processing order-confirmed event", e);
        }
    }
}
