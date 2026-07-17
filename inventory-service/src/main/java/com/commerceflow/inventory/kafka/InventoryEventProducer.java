package com.commerceflow.inventory.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.common.event.InventoryEvent;
import com.commerceflow.common.util.CorrelationIdGenerator;
import com.commerceflow.inventory.entity.InventoryItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Publishes inventory events to Kafka:
 * - inventory-updated: a stock level changed (restock / adjustment / return)
 * - inventory-reserved: stock held for an order (saga success)
 * - inventory-reservation-failed: not enough stock (saga compensation)
 * - inventory-out-of-stock: available dropped to zero
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishInventoryUpdated(InventoryItem item) {
        InventoryEvent payload = build(item, null);
        send(EventConstants.TOPIC_INVENTORY_UPDATED, EventConstants.EVT_INVENTORY_UPDATED, item.getProductId(), payload);
        log.info("Published inventory-updated for productId={}", item.getProductId());
    }

    public void publishInventoryReserved(InventoryItem item, Long orderId) {
        InventoryEvent payload = InventoryEvent.builder()
                .productId(item.getProductId())
                .variantId(item.getVariantId())
                .sku(item.getSku())
                .warehouseId(item.getWarehouseId())
                .quantityAvailable(item.getQuantityAvailable())
                .quantityReserved(item.getQuantityReserved())
                .orderId(orderId)
                .updatedAt(Instant.now())
                .build();
        send(EventConstants.TOPIC_INVENTORY_RESERVED, EventConstants.EVT_INVENTORY_RESERVED, item.getProductId(), payload);
        log.info("Published inventory-reserved for productId={}, orderId={}", item.getProductId(), orderId);
    }

    public void publishReservationFailed(Long productId, Long variantId, String sku, Long orderId,
                                          int quantityRequested, String reason) {
        InventoryEvent payload = InventoryEvent.builder()
                .productId(productId)
                .variantId(variantId)
                .sku(sku)
                .orderId(orderId)
                .quantityRequested(quantityRequested)
                .reason(reason)
                .updatedAt(Instant.now())
                .build();
        send(EventConstants.TOPIC_INVENTORY_RESERVATION_FAILED, EventConstants.EVT_INVENTORY_RESERVATION_FAILED, productId, payload);
        log.warn("Published inventory-reservation-failed for productId={}, orderId={}: {}", productId, orderId, reason);
    }

    public void publishOutOfStock(InventoryItem item) {
        InventoryEvent payload = build(item, null);
        send(EventConstants.TOPIC_INVENTORY_OUT_OF_STOCK, EventConstants.EVT_INVENTORY_OUT_OF_STOCK, item.getProductId(), payload);
        log.warn("Published inventory-out-of-stock for productId={}", item.getProductId());
    }

    private InventoryEvent build(InventoryItem item, Long orderId) {
        return InventoryEvent.builder()
                .productId(item.getProductId())
                .variantId(item.getVariantId())
                .sku(item.getSku())
                .warehouseId(item.getWarehouseId())
                .quantityAvailable(item.getQuantityAvailable())
                .quantityReserved(item.getQuantityReserved())
                .orderId(orderId)
                .updatedAt(Instant.now())
                .build();
    }

    private void send(String topic, String eventType, Long key, InventoryEvent payload) {
        BaseEvent<InventoryEvent> event = BaseEvent.of(
                eventType,
                "inventory-service",
                CorrelationIdGenerator.generate("inventory" + key),
                payload
        );
        kafkaTemplate.send(topic, String.valueOf(key), event);
    }
}
