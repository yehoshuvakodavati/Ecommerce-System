package com.commerceflow.product.entity;

/**
 * Lifecycle status of a product, distinct from the soft {@code is_active} flag.
 *
 * <ul>
 *   <li>{@link #ACTIVE} — listed and purchasable.</li>
 *   <li>{@link #OUT_OF_STOCK} — listed but temporarily unavailable; kept in sync
 *       from inventory-service via the {@code inventory-out-of-stock} event.</li>
 *   <li>{@link #DISCONTINUED} — permanently retired; hidden from the storefront.</li>
 * </ul>
 *
 * <p>Stored as an {@code ENUM} column in MySQL (see
 * {@code docs/database/product-service-mysql-schema.sql}) and mapped with
 * {@link jakarta.persistence.EnumType#STRING} so the wire value is stable.
 */
public enum ProductStatus {
    ACTIVE,
    OUT_OF_STOCK,
    DISCONTINUED
}
