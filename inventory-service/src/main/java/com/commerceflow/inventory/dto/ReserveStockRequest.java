package com.commerceflow.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request to reserve stock for an order. Sent during the order saga's
 * inventory step (either directly or via a Kafka {@code order-created} event).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReserveStockRequest {

    @NotNull(message = "Order ID is required")
    private Long orderId;

    @NotEmpty(message = "At least one item is required")
    @Valid
    private List<ReserveItemRequest> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReserveItemRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;
        private Long variantId;
        private Long warehouseId;
        private String sku;
        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
    }
}
