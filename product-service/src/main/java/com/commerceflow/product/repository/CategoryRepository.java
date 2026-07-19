package com.commerceflow.product.repository;

import com.commerceflow.product.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Category> findByParentIdIsNullAndIsActiveTrueOrderBySortOrderAsc();

    List<Category> findByParentIdAndIsActiveTrueOrderBySortOrderAsc(Long parentId);

    /**
     * Batch lookup by ids — used by the mapper to resolve category names/slugs
     * for a product's assigned categories in a single query (avoids N+1).
     */
    List<Category> findAllByIdIn(Collection<Long> ids);
}
