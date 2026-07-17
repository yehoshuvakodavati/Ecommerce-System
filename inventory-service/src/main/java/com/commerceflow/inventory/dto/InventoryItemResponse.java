package com.commerceflow.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryItemResponse {

    private Long id;
    private Long productId;
    private Long variantId;
    private Long warehouseId;
    private String sku;
    private Integer quantityAvailable;
    private Integer quantityReserved;
    private Integer sellable;
    private Integer reorderLevel;
    private Integer reorderQuantity;
    private Boolean lowStock;
    private LocalDateTime lastRestockedAt;
    private LocalDateTime updatedAt;
}
