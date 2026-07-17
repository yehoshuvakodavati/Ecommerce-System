package com.commerceflow.inventory.repository;

import com.commerceflow.inventory.entity.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    List<InventoryItem> findByProductId(Long productId);

    Optional<InventoryItem> findBySku(String sku);

    Optional<InventoryItem> findByProductIdAndVariantIdAndWarehouseId(Long productId, Long variantId, Long warehouseId);

    List<InventoryItem> findByProductIdAndWarehouseId(Long productId, Long warehouseId);

    /**
     * Total available and reserved quantities across all warehouses for a product.
     * Returns one row: [productId, sumAvailable, sumReserved].
     */
    @Query("""
            SELECT i.productId, COALESCE(SUM(i.quantityAvailable), 0), COALESCE(SUM(i.quantityReserved), 0)
            FROM InventoryItem i
            WHERE i.productId = :productId
            GROUP BY i.productId
            """)
    Object aggregateForProduct(@Param("productId") Long productId);

    /**
     * Items whose available quantity has dropped to or below the reorder level.
     */
    @Query("""
            SELECT i FROM InventoryItem i
            WHERE i.quantityAvailable <= i.reorderLevel
            """)
    List<InventoryItem> findLowStock();
}
