package com.commerceflow.product.service;

import com.commerceflow.common.dto.PageResponse;
import com.commerceflow.product.dto.CreateProductRequest;
import com.commerceflow.product.dto.ProductResponse;
import com.commerceflow.product.dto.ProductSummaryResponse;
import com.commerceflow.product.dto.UpdateProductRequest;

import java.math.BigDecimal;
import java.util.List;

/**
 * Catalog operations for products and their projections (variants, images,
 * attributes, category associations).
 *
 * <p>Implementation lives in {@link com.commerceflow.product.service.impl.ProductServiceImpl}.
 */
public interface ProductService {

    ProductResponse createProduct(CreateProductRequest request);

    ProductResponse getProduct(Long id);

    ProductResponse getBySlug(String slug);

    List<ProductSummaryResponse> getFeatured();

    List<ProductSummaryResponse> getLatest();

    PageResponse<ProductSummaryResponse> search(String q, Long categoryId, Long brandId,
                                                BigDecimal minPrice, BigDecimal maxPrice,
                                                Boolean inStockOnly,
                                                String sort, int page, int size);

    PageResponse<ProductSummaryResponse> getByCategory(Long categoryId, int page, int size);

    PageResponse<ProductSummaryResponse> getRelated(Long productId, int page, int size);

    ProductResponse updateProduct(Long id, UpdateProductRequest request);

    /**
     * Apply an inventory-service projection (Kafka-driven) to the denormalized
     * {@code stockQuantity} / {@code status} of a product. The single source of
     * truth for stock is inventory-service; this keeps the catalog's cached
     * projection in sync.
     *
     * @param productId        the product to update
     * @param quantityAvailable the latest available-stock figure, or {@code null} to no-op
     */
    void applyInventoryUpdate(Long productId, Integer quantityAvailable);

    void deleteProduct(Long id);
}
