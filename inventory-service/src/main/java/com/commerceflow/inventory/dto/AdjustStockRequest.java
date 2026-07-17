package com.commerceflow.inventory.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdjustStockRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    private Long variantId;
    private Long warehouseId;

    @NotNull(message = "Quantity delta is required")
    private Integer quantityDelta;

    private String reason;
    private Long performedBy;
}
