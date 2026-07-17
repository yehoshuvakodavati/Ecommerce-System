package com.commerceflow.inventory.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Inventory item — maps to the {@code inventory_items} table.
 * Tracks available and reserved quantities per product/variant/warehouse.
 * Uses {@code @Version} for optimistic locking during concurrent stock operations.
 * DB CHECK constraints guarantee {@code quantity_available >= 0} and
 * {@code quantity_reserved >= 0}; {@code (product_id, variant_id, warehouse_id)} is unique.
 */
@Entity
@Table(name = "inventory_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_inventory_product_variant_warehouse",
                columnNames = {"product_id", "variant_id", "warehouse_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "variant_id")
    private Long variantId;

    @Column(name = "warehouse_id")
    private Long warehouseId;

    @Column(nullable = false, length = 100)
    private String sku;

    @Column(name = "quantity_available", nullable = false)
    @Builder.Default
    private Integer quantityAvailable = 0;

    @Column(name = "quantity_reserved", nullable = false)
    @Builder.Default
    private Integer quantityReserved = 0;

    @Column(name = "reorder_level", nullable = false)
    @Builder.Default
    private Integer reorderLevel = 10;

    @Column(name = "reorder_quantity", nullable = false)
    @Builder.Default
    private Integer reorderQuantity = 50;

    @Version
    @Builder.Default
    private Long version = 0L;

    @Column(name = "last_restocked_at")
    private LocalDateTime lastRestockedAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * The quantity that can actually be sold: available minus reserved.
     */
    public int sellableQuantity() {
        return quantityAvailable - quantityReserved;
    }
}
