package com.commerceflow.common.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Payload for inventory Kafka events.
 * - inventory-updated: stock level changed (restock, adjustment, return)
 * - inventory-reserved: stock held for an order (saga success)
 * - inventory-reservation-failed: not enough stock to hold (saga compensation)
 * - inventory-out-of-stock: available dropped to zero
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryEvent {

    private Long productId;
    private Long variantId;
    private String sku;
    private Long warehouseId;
    private Integer quantityAvailable;
    private Integer quantityReserved;

    // Present on reservation / reservation-failed events
    private Long orderId;

    // Present on reservation-failed events
    private Integer quantityRequested;
    private String reason;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant updatedAt;
}
