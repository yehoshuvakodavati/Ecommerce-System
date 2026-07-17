package com.commerceflow.product.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Lightweight product representation for list/search results.
 * Omits heavy child collections; includes the primary image URL and a cached
 * in-stock indicator (populated by joining inventory, when available).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSummaryResponse {

    private Long id;
    private String name;
    private String slug;
    private String sku;
    private BigDecimal price;
    private BigDecimal comparePrice;
    private String primaryImageUrl;
    private BigDecimal avgRating;
    private Integer reviewCount;
    private Boolean isFeatured;
    private Boolean inStock;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;
}
