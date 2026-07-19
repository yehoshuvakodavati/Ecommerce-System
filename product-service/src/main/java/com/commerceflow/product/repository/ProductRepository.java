package com.commerceflow.product.repository;

import com.commerceflow.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySlug(String slug);

    Optional<Product> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySlug(String slug);

    Page<Product> findByIsActiveTrue(Pageable pageable);

    Page<Product> findByIsActiveTrueAndIsFeaturedTrue(Pageable pageable);

    /**
     * Most recently created active products (for the storefront "New Arrivals" rail).
     */
    Page<Product> findByIsActiveTrueOrderByCreatedAtDesc(Pageable pageable);

    /**
     * All active products assigned to a given category, joining through the
     * {@code product_categories} association table. Satisfies the
     * {@code findByCategoryId} lookup named by the session 5.1 specification.
     */
    @Query("""
            SELECT DISTINCT p FROM Product p
            JOIN p.categories pc
            WHERE p.isActive = true
              AND pc.id.categoryId = :categoryId
            """)
    Page<Product> findByCategoryId(@Param("categoryId") Long categoryId, Pageable pageable);

    /**
     * Filtered + paginated product search.
     * Any combination of q (ILIKE on name/sku), categoryId, brandId, and price range may be null.
     * Category filtering joins the product_categories table.
     */
    @Query("""
            SELECT DISTINCT p FROM Product p
            LEFT JOIN p.categories pc
            WHERE p.isActive = true
              AND (CAST(:q AS text) IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', CAST(:q AS text), '%'))
                                OR LOWER(p.sku) LIKE LOWER(CONCAT('%', CAST(:q AS text), '%')))
              AND (:categoryId IS NULL OR pc.id.categoryId = :categoryId)
              AND (:brandId IS NULL OR p.brandId = :brandId)
              AND (:minPrice IS NULL OR p.price >= :minPrice)
              AND (:maxPrice IS NULL OR p.price <= :maxPrice)
            """)
    Page<Product> search(@Param("q") String q,
                         @Param("categoryId") Long categoryId,
                         @Param("brandId") Long brandId,
                         @Param("minPrice") BigDecimal minPrice,
                         @Param("maxPrice") BigDecimal maxPrice,
                         Pageable pageable);

    /**
     * Products in the same category as the given product, excluding the product itself.
     */
    @Query("""
            SELECT DISTINCT p FROM Product p
            LEFT JOIN p.categories pc
            WHERE p.isActive = true
              AND pc.id.categoryId IN (
                  SELECT pc2.id.categoryId FROM ProductCategory pc2
                  WHERE pc2.id.productId = :productId
              )
              AND p.id <> :productId
            """)
    Page<Product> findRelated(@Param("productId") Long productId, Pageable pageable);
}
