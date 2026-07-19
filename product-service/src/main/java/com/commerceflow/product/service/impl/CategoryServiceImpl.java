package com.commerceflow.product.service.impl;

import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.product.dto.CategoryRequest;
import com.commerceflow.product.dto.CategoryResponse;
import com.commerceflow.product.entity.Category;
import com.commerceflow.product.exception.DuplicateResourceException;
import com.commerceflow.product.exception.ResourceNotFoundException;
import com.commerceflow.product.repository.CategoryRepository;
import com.commerceflow.product.repository.ProductCategoryRepository;
import com.commerceflow.product.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductCategoryRepository productCategoryRepository;

    @Override
    @Transactional
    @CacheEvict(value = "categories", allEntries = true)
    public CategoryResponse createCategory(CategoryRequest request) {
        if (categoryRepository.existsBySlug(request.getSlug())) {
            throw new DuplicateResourceException("Category", "slug", request.getSlug());
        }
        // "Category name must be unique" (session 5.1 spec) — enforced in
        // addition to slug uniqueness, which remains the canonical key.
        if (categoryRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("Category", "name", request.getName());
        }
        if (request.getParentId() != null && !categoryRepository.existsById(request.getParentId())) {
            throw new ResourceNotFoundException("Category", request.getParentId());
        }
        Category category = Category.builder()
                .parentId(request.getParentId())
                .name(request.getName())
                .slug(request.getSlug())
                .description(request.getDescription())
                .imageUrl(request.getImageUrl())
                .sortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0)
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();
        Category saved = categoryRepository.save(category);
        log.info("Created category: id={}, slug={}", saved.getId(), saved.getSlug());
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "categories", key = "'tree'")
    public List<CategoryResponse> getCategoryTree() {
        return categoryRepository.findByParentIdIsNullAndIsActiveTrueOrderBySortOrderAsc().stream()
                .map(this::mapToResponseWithChildren)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "category", key = "#slug")
    public CategoryResponse getBySlug(String slug) {
        Category category = categoryRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Category", slug));
        return mapToResponse(category);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"categories", "category"}, allEntries = true)
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
        if (request.getParentId() != null && request.getParentId().equals(id)) {
            throw BusinessException.badRequest("A category cannot be its own parent");
        }
        // Name uniqueness: only enforce if the name is actually changing, so a
        // no-op update on the same category does not trip its own row.
        if (!request.getName().equals(category.getName())
                && categoryRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("Category", "name", request.getName());
        }
        // Slug uniqueness: only enforce if the slug is actually changing.
        if (!request.getSlug().equals(category.getSlug())
                && categoryRepository.existsBySlug(request.getSlug())) {
            throw new DuplicateResourceException("Category", "slug", request.getSlug());
        }
        category.setParentId(request.getParentId());
        category.setName(request.getName());
        category.setSlug(request.getSlug());
        category.setDescription(request.getDescription());
        category.setImageUrl(request.getImageUrl());
        category.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        if (request.getIsActive() != null) {
            category.setIsActive(request.getIsActive());
        }
        log.info("Updated category: id={}", id);
        return mapToResponse(category);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"categories", "category"}, allEntries = true)
    public void deleteCategory(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Category", id);
        }
        // Business rule: prevent deleting a category that still contains products.
        long productCount = productCategoryRepository.countByIdCategoryId(id);
        if (productCount > 0) {
            throw BusinessException.conflict(
                    "Cannot delete category " + id + " — it still contains " + productCount + " product(s). " +
                    "Reassign or remove its products first.");
        }
        categoryRepository.deleteById(id);
        log.info("Deleted category: id={}", id);
    }

    private CategoryResponse mapToResponseWithChildren(Category category) {
        List<CategoryResponse> children = categoryRepository
                .findByParentIdAndIsActiveTrueOrderBySortOrderAsc(category.getId())
                .stream()
                .map(this::mapToResponseWithChildren)
                .collect(Collectors.toList());
        return CategoryResponse.builder()
                .id(category.getId())
                .parentId(category.getParentId())
                .name(category.getName())
                .slug(category.getSlug())
                .description(category.getDescription())
                .imageUrl(category.getImageUrl())
                .sortOrder(category.getSortOrder())
                .isActive(category.getIsActive())
                .children(children)
                .build();
    }

    private CategoryResponse mapToResponse(Category category) {
        return CategoryResponse.builder()
                .id(category.getId())
                .parentId(category.getParentId())
                .name(category.getName())
                .slug(category.getSlug())
                .description(category.getDescription())
                .imageUrl(category.getImageUrl())
                .sortOrder(category.getSortOrder())
                .isActive(category.getIsActive())
                .children(List.of())
                .build();
    }
}
