package com.commerceflow.common.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payload for cart lifecycle Kafka events.
 * - cart-created: a new cart was initialized for a user or guest session
 * - cart-item-added: an item was added (used by analytics/recommendation services)
 * - cart-abandoned: an active cart was abandoned
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartEvent {

    private Long cartId;
    private Long userId;
    private String sessionId;
    private Integer itemCount;
    private BigDecimal subtotal;
    private String currency;

    // Present on cart-item-added
    private Long productId;
    private Long variantId;
    private Integer quantity;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant eventTimestamp;
}
