package com.commerceflow.common.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payload for product lifecycle Kafka events (created / updated / deleted).
 * Emitted by product-service; consumed by search, inventory, recommendation, and analytics services.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductEvent {

    private Long productId;
    private String sku;
    private String name;
    private String slug;
    private BigDecimal price;
    private BigDecimal comparePrice;
    private String currency;
    private Boolean isActive;
    private Boolean isFeatured;
    private Long brandId;
    private Long primaryCategoryId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant updatedAt;
}
