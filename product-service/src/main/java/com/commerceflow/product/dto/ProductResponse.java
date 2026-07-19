package com.commerceflow.product.dto;

import com.commerceflow.product.entity.ProductStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {

    private Long id;
    private Long sellerId;
    private Long brandId;
    private String brandName;
    private String sku;
    private String name;
    private String slug;
    private String description;
    private String shortDescription;
    private BigDecimal price;
    private BigDecimal comparePrice;
    private BigDecimal costPrice;
    private BigDecimal weightKg;
    private ProductStatus status;
    private BigDecimal discountPercentage;
    private Integer stockQuantity;
    private Boolean inStock;
    private Boolean isActive;
    private Boolean isFeatured;
    private BigDecimal avgRating;
    private Integer reviewCount;
    private String seoTitle;
    private String seoDescription;
    private String metaKeywords;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;

    @JsonProperty("updated_at")
    private LocalDateTime updatedAt;

    private List<VariantResponse> variants;
    private List<ImageResponse> images;
    private List<AttributeResponse> attributes;
    private List<CategoryResponse> categories;
    private Long primaryCategoryId;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariantResponse {
        private Long id;
        private String sku;
        private String name;
        private BigDecimal priceAdjustment;
        private BigDecimal weightAdjustment;
        private Boolean isActive;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImageResponse {
        private Long id;
        private String url;
        private String altText;
        private Integer sortOrder;
        private Boolean isPrimary;
        private Long variantId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttributeResponse {
        private Long id;
        private String name;
        private String value;
        private Integer displayOrder;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategoryResponse {
        private Long id;
        private String name;
        private String slug;
        private Boolean isPrimary;
    }
}
