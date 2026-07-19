package com.commerceflow.product.repository;

import com.commerceflow.product.entity.ProductCategory;
import com.commerceflow.product.entity.ProductCategoryId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductCategoryRepository extends JpaRepository<ProductCategory, ProductCategoryId> {

    List<ProductCategory> findByIdProductId(Long productId);

    void deleteByIdProductId(Long productId);

    /**
     * Number of products assigned to a category. Used to enforce the
     * "cannot delete a category that still contains products" business rule.
     */
    long countByIdCategoryId(Long categoryId);
}
