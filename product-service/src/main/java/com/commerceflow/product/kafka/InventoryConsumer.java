package com.commerceflow.product.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.common.event.InventoryEvent;
import com.commerceflow.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consumes inventory events from inventory-service to keep the product
 * catalog's denormalized stock projection in sync.
 *
 * <p>The authoritative stock ledger lives in inventory-service; product-service
 * maintains a cached {@code stock_quantity} + {@code status} (ACTIVE /
 * OUT_OF_STOCK) so the storefront can show availability and filter by
 * in-stock products without a synchronous cross-service call.
 *
 * <p>Listeners:
 * <ul>
 *   <li>{@code inventory-updated} — restock / adjustment / return; apply the new
 *       available quantity and recompute status.</li>
 *   <li>{@code inventory-out-of-stock} — available dropped to zero; mark the
 *       product OUT_OF_STOCK.</li>
 * </ul>
 *
 * <p>Like the other services' consumers, payloads are deserialized into the
 * shared {@link BaseEvent} envelope and the typed {@link InventoryEvent}
 * payload (trusted via {@code spring.json.trusted.packages}). Failures are
 * logged but do not crash the consumer; in production these would route to a
 * DLQ (see {@code EventConstants.DLQ_PREFIX}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryConsumer {

    private final ProductService productService;

    @KafkaListener(topics = EventConstants.TOPIC_INVENTORY_UPDATED, groupId = "product-service-group")
    public void onInventoryUpdated(@Payload BaseEvent<InventoryEvent> event) {
        log.info("Received inventory-updated event: {}", event.getEventId());
        try {
            InventoryEvent payload = event.getPayload();
            if (payload == null || payload.getProductId() == null) {
                log.warn("inventory-updated event missing productId: {}", event.getEventId());
                return;
            }
            Integer available = payload.getQuantityAvailable();
            productService.applyInventoryUpdate(payload.getProductId(), available);
        } catch (Exception e) {
            log.error("Error processing inventory-updated event {}", event.getEventId(), e);
        }
    }

    @KafkaListener(topics = EventConstants.TOPIC_INVENTORY_OUT_OF_STOCK, groupId = "product-service-group")
    public void onOutOfStock(@Payload BaseEvent<InventoryEvent> event) {
        log.info("Received inventory-out-of-stock event: {}", event.getEventId());
        try {
            InventoryEvent payload = event.getPayload();
            if (payload == null || payload.getProductId() == null) {
                log.warn("inventory-out-of-stock event missing productId: {}", event.getEventId());
                return;
            }
            // Out-of-stock means zero available.
            productService.applyInventoryUpdate(payload.getProductId(), 0);
        } catch (Exception e) {
            log.error("Error processing inventory-out-of-stock event {}", event.getEventId(), e);
        }
    }
}
