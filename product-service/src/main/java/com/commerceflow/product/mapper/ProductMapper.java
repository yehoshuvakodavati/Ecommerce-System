package com.commerceflow.product.mapper;

import com.commerceflow.product.dto.ProductResponse;
import com.commerceflow.product.dto.ProductSummaryResponse;
import com.commerceflow.product.entity.*;
import com.commerceflow.product.repository.BrandRepository;
import com.commerceflow.product.repository.CategoryRepository;
import com.commerceflow.product.repository.ProductCategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Maps {@link Product} aggregates to their response DTOs.
 *
 * <p>Centralizing mapping here (instead of inline in the service) fixes the
 * original N+1 problems:
 * <ul>
 *   <li>Category names/slugs are resolved with a single {@code findAllByIdIn}
 *       batch query, then looked up from an in-memory map — not one query per
 *       category per product.</li>
 *   <li>Brand name is resolved per product (single row); acceptable.</li>
 *   <li>Child collections (variants/images/attributes) are read from the
 *       already-loaded aggregate within the transactional session.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class ProductMapper {

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductCategoryRepository productCategoryRepository;

    /** Map a single product (with its children loaded) to the full response. */
    public ProductResponse toResponse(Product product) {
        return toResponse(product, resolvePrimaryCategoryId(product));
    }

    public ProductResponse toResponse(Product product, Long primaryCategoryId) {
        String brandName = Optional.ofNullable(product.getBrandId())
                .flatMap(brandRepository::findById)
                .map(Brand::getName)
                .orElse(null);

        List<ProductResponse.CategoryResponse> categories = resolveCategoryResponses(product);

        return ProductResponse.builder()
                .id(product.getId())
                .sellerId(product.getSellerId())
                .brandId(product.getBrandId())
                .brandName(brandName)
                .sku(product.getSku())
                .name(product.getName())
                .slug(product.getSlug())
                .description(product.getDescription())
                .shortDescription(product.getShortDescription())
                .price(product.getPrice())
                .comparePrice(product.getComparePrice())
                .costPrice(product.getCostPrice())
                .weightKg(product.getWeightKg())
                .status(product.getStatus())
                .discountPercentage(product.getDiscountPercentage())
                .stockQuantity(product.getStockQuantity())
                .inStock(isInStock(product))
                .isActive(product.getIsActive())
                .isFeatured(product.getIsFeatured())
                .avgRating(product.getAvgRating())
                .reviewCount(product.getReviewCount())
                .seoTitle(product.getSeoTitle())
                .seoDescription(product.getSeoDescription())
                .metaKeywords(product.getMetaKeywords())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .variants(product.getVariants().stream()
                        .map(this::toVariantResponse)
                        .collect(Collectors.toList()))
                .images(product.getImages().stream()
                        .sorted(Comparator.comparingInt(ProductImage::getSortOrder))
                        .map(this::toImageResponse)
                        .collect(Collectors.toList()))
                .attributes(product.getAttributes().stream()
                        .sorted(Comparator.comparingInt(ProductAttribute::getDisplayOrder))
                        .map(this::toAttributeResponse)
                        .collect(Collectors.toList()))
                .categories(categories)
                .primaryCategoryId(primaryCategoryId)
                .build();
    }

    /** Map a product to the lightweight summary (list/search results). */
    public ProductSummaryResponse toSummary(Product product) {
        String primaryImage = product.getImages().stream()
                .filter(ProductImage::getIsPrimary)
                .map(ProductImage::getUrl)
                .findFirst()
                .or(() -> product.getImages().stream().map(ProductImage::getUrl).findFirst())
                .orElse(null);

        return ProductSummaryResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .slug(product.getSlug())
                .sku(product.getSku())
                .price(product.getPrice())
                .comparePrice(product.getComparePrice())
                .primaryImageUrl(primaryImage)
                .status(product.getStatus())
                .discountPercentage(product.getDiscountPercentage())
                .stockQuantity(product.getStockQuantity())
                .avgRating(product.getAvgRating())
                .reviewCount(product.getReviewCount())
                .isFeatured(product.getIsFeatured())
                .inStock(isInStock(product))
                .createdAt(product.getCreatedAt())
                .build();
    }

    // ===================== Batch-aware category resolution =====================

    /**
     * Resolve the category responses for a product using a single batch query
     * instead of one findById per category.
     */
    private List<ProductResponse.CategoryResponse> resolveCategoryResponses(Product product) {
        List<ProductCategory> links = productCategoryRepository.findByIdProductId(product.getId());
        if (links.isEmpty()) {
            return List.of();
        }
        Set<Long> categoryIds = links.stream()
                .map(pc -> pc.getId().getCategoryId())
                .collect(Collectors.toSet());
        Map<Long, Category> byId = categoryRepository.findAllByIdIn(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));

        return links.stream()
                .map(pc -> {
                    Long categoryId = pc.getId().getCategoryId();
                    Category category = byId.get(categoryId);
                    return ProductResponse.CategoryResponse.builder()
                            .id(categoryId)
                            .name(category != null ? category.getName() : "Unknown")
                            .slug(category != null ? category.getSlug() : null)
                            .isPrimary(pc.getIsPrimary())
                            .build();
                })
                .collect(Collectors.toList());
    }

    private Long resolvePrimaryCategoryId(Product product) {
        return productCategoryRepository.findByIdProductId(product.getId()).stream()
                .filter(ProductCategory::getIsPrimary)
                .map(pc -> pc.getId().getCategoryId())
                .findFirst()
                .orElse(null);
    }

    private boolean isInStock(Product product) {
        return product.getStatus() == ProductStatus.ACTIVE
                && product.getStockQuantity() != null
                && product.getStockQuantity() > 0;
    }

    private ProductResponse.VariantResponse toVariantResponse(ProductVariant v) {
        return ProductResponse.VariantResponse.builder()
                .id(v.getId())
                .sku(v.getSku())
                .name(v.getName())
                .priceAdjustment(v.getPriceAdjustment())
                .weightAdjustment(v.getWeightAdjustment())
                .isActive(v.getIsActive())
                .build();
    }

    private ProductResponse.ImageResponse toImageResponse(ProductImage i) {
        return ProductResponse.ImageResponse.builder()
                .id(i.getId())
                .url(i.getUrl())
                .altText(i.getAltText())
                .sortOrder(i.getSortOrder())
                .isPrimary(i.getIsPrimary())
                .variantId(i.getVariantId())
                .build();
    }

    private ProductResponse.AttributeResponse toAttributeResponse(ProductAttribute a) {
        return ProductResponse.AttributeResponse.builder()
                .id(a.getId())
                .name(a.getName())
                .value(a.getValue())
                .displayOrder(a.getDisplayOrder())
                .build();
    }
}
