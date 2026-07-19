package com.commerceflow.product.dto;

import com.commerceflow.product.entity.ProductStatus;
import com.commerceflow.product.validation.ValidSlug;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateProductRequest {

    @NotNull(message = "Seller ID is required")
    private Long sellerId;

    private Long brandId;

    @NotBlank(message = "SKU is required")
    @Size(max = 100, message = "SKU must be at most 100 characters")
    private String sku;

    @NotBlank(message = "Name is required")
    @Size(max = 255, message = "Name must be at most 255 characters")
    private String name;

    @NotBlank(message = "Slug is required")
    @Size(max = 255, message = "Slug must be at most 255 characters")
    @ValidSlug
    private String slug;

    private String description;
    private String shortDescription;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", message = "Price must be non-negative")
    private BigDecimal price;

    @DecimalMin(value = "0.0", message = "Compare price must be non-negative")
    private BigDecimal comparePrice;

    private BigDecimal costPrice;
    private BigDecimal weightKg;

    /** Optional on create; defaults to ACTIVE. */
    private ProductStatus status;

    @DecimalMin(value = "0.0", message = "Discount percentage must be non-negative")
    @DecimalMax(value = "100.0", message = "Discount percentage must not exceed 100")
    private BigDecimal discountPercentage;

    @Min(value = 0, message = "Stock quantity must be non-negative")
    private Integer stockQuantity;

    private Boolean isActive = true;
    private Boolean isFeatured = false;
    private String seoTitle;
    private String seoDescription;
    private String metaKeywords;

    @Valid
    private List<VariantRequest> variants;

    @Valid
    private List<ImageRequest> images;

    @Valid
    private List<AttributeRequest> attributes;

    private List<Long> categoryIds;
    private Long primaryCategoryId;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariantRequest {
        @NotBlank(message = "Variant SKU is required")
        private String sku;
        private String name;
        private BigDecimal priceAdjustment;
        private BigDecimal weightAdjustment;
        private Boolean isActive = true;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImageRequest {
        @NotBlank(message = "Image URL is required")
        private String url;
        private String altText;
        private Integer sortOrder = 0;
        private Boolean isPrimary = false;
        private Long variantId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttributeRequest {
        @NotBlank(message = "Attribute name is required")
        private String name;
        @NotBlank(message = "Attribute value is required")
        private String value;
        private Integer displayOrder = 0;
    }
}
