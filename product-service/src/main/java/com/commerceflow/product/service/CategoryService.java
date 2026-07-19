package com.commerceflow.product.service;

import com.commerceflow.product.dto.CategoryRequest;
import com.commerceflow.product.dto.CategoryResponse;

import java.util.List;

/**
 * Catalog operations for product categories (hierarchical, slug-keyed).
 *
 * <p>Implementation lives in {@link com.commerceflow.product.service.impl.CategoryServiceImpl}.
 */
public interface CategoryService {

    CategoryResponse createCategory(CategoryRequest request);

    List<CategoryResponse> getCategoryTree();

    CategoryResponse getBySlug(String slug);

    CategoryResponse updateCategory(Long id, CategoryRequest request);

    void deleteCategory(Long id);
}
