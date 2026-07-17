package com.commerceflow.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockLevelResponse {

    private Long productId;
    private Long variantId;
    private String sku;
    private Integer totalAvailable;
    private Integer totalReserved;
    private Integer sellable;
    private Boolean inStock;
}
