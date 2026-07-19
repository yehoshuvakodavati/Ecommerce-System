package com.commerceflow.product.dto;

import com.commerceflow.product.entity.ProductStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Partial update of a product. Fields that are left null are not changed.
 * Collections, when provided, fully replace the existing set.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProductRequest {

    private Long brandId;
    private String name;
    private String slug;
    private String description;
    private String shortDescription;

    @DecimalMin(value = "0.0", message = "Price must be non-negative")
    private BigDecimal price;
    private BigDecimal comparePrice;
    private BigDecimal costPrice;
    private BigDecimal weightKg;

    private ProductStatus status;

    @DecimalMin(value = "0.0", message = "Discount percentage must be non-negative")
    @DecimalMax(value = "100.0", message = "Discount percentage must not exceed 100")
    private BigDecimal discountPercentage;

    @Min(value = 0, message = "Stock quantity must be non-negative")
    private Integer stockQuantity;

    private Boolean isActive;
    private Boolean isFeatured;
    private String seoTitle;
    private String seoDescription;
    private String metaKeywords;

    @Valid
    private List<CreateProductRequest.VariantRequest> variants;

    @Valid
    private List<CreateProductRequest.ImageRequest> images;

    @Valid
    private List<CreateProductRequest.AttributeRequest> attributes;

    private List<Long> categoryIds;
    private Long primaryCategoryId;
}
