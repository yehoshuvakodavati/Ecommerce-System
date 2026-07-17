package com.commerceflow.product.entity;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Composite key for the {@code product_categories} join table.
 */
@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductCategoryId implements Serializable {

    private Long productId;
    private Long categoryId;
}
