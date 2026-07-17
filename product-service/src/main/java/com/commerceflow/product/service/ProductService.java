package com.commerceflow.product.service;

import com.commerceflow.common.dto.PageResponse;
import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.product.dto.CreateProductRequest;
import com.commerceflow.product.dto.ProductResponse;
import com.commerceflow.product.dto.ProductSummaryResponse;
import com.commerceflow.product.dto.UpdateProductRequest;
import com.commerceflow.product.entity.*;
import com.commerceflow.product.kafka.ProductEventProducer;
import com.commerceflow.product.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final ProductAttributeRepository attributeRepository;
    private final ProductCategoryRepository productCategoryRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductEventProducer eventProducer;

    // ===================== Create =====================

    @Transactional
    @CacheEvict(value = {"products", "product"}, allEntries = true)
    public ProductResponse createProduct(CreateProductRequest request) {
        if (productRepository.existsBySku(request.getSku())) {
            throw BusinessException.alreadyExists("Product", "sku", request.getSku());
        }
        if (productRepository.existsBySlug(request.getSlug())) {
            throw BusinessException.alreadyExists("Product", "slug", request.getSlug());
        }
        validateCategories(request.getCategoryIds(), request.getPrimaryCategoryId());

        Product product = Product.builder()
                .sellerId(request.getSellerId())
                .brandId(request.getBrandId())
                .sku(request.getSku())
                .name(request.getName())
                .slug(request.getSlug())
                .description(request.getDescription())
                .shortDescription(request.getShortDescription())
                .price(request.getPrice())
                .comparePrice(request.getComparePrice())
                .costPrice(request.getCostPrice())
                .weightKg(request.getWeightKg())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .isFeatured(request.getIsFeatured() != null ? request.getIsFeatured() : false)
                .seoTitle(request.getSeoTitle())
                .seoDescription(request.getSeoDescription())
                .metaKeywords(request.getMetaKeywords())
                .build();

        // Variants
        if (request.getVariants() != null) {
            for (CreateProductRequest.VariantRequest vr : request.getVariants()) {
                if (variantRepository.existsBySku(vr.getSku())) {
                    throw BusinessException.alreadyExists("Variant", "sku", vr.getSku());
                }
                ProductVariant variant = ProductVariant.builder()
                        .sku(vr.getSku())
                        .name(vr.getName())
                        .priceAdjustment(vr.getPriceAdjustment() != null ? vr.getPriceAdjustment() : BigDecimal.ZERO)
                        .weightAdjustment(vr.getWeightAdjustment() != null ? vr.getWeightAdjustment() : BigDecimal.ZERO)
                        .isActive(vr.getIsActive() != null ? vr.getIsActive() : true)
                        .build();
                product.addVariant(variant);
            }
        }

        // Images
        if (request.getImages() != null) {
            for (CreateProductRequest.ImageRequest ir : request.getImages()) {
                ProductImage image = ProductImage.builder()
                        .variantId(ir.getVariantId())
                        .url(ir.getUrl())
                        .altText(ir.getAltText())
                        .sortOrder(ir.getSortOrder() != null ? ir.getSortOrder() : 0)
                        .isPrimary(ir.getIsPrimary() != null ? ir.getIsPrimary() : false)
                        .build();
                product.addImage(image);
            }
        }

        // Attributes
        if (request.getAttributes() != null) {
            for (CreateProductRequest.AttributeRequest ar : request.getAttributes()) {
                ProductAttribute attribute = ProductAttribute.builder()
                        .name(ar.getName())
                        .value(ar.getValue())
                        .displayOrder(ar.getDisplayOrder() != null ? ar.getDisplayOrder() : 0)
                        .build();
                product.addAttribute(attribute);
            }
        }

        Product saved = productRepository.save(product);

        // Categories (join table)
        Long primaryCategoryId = request.getPrimaryCategoryId();
        if (request.getCategoryIds() != null) {
            for (Long categoryId : request.getCategoryIds()) {
                ProductCategory pc = ProductCategory.builder()
                        .id(new ProductCategoryId(saved.getId(), categoryId))
                        .isPrimary(categoryId.equals(primaryCategoryId))
                        .product(saved)
                        .build();
                productCategoryRepository.save(pc);
            }
        }

        eventProducer.publishProductCreated(saved, primaryCategoryId);
        log.info("Created product: id={}, sku={}", saved.getId(), saved.getSku());
        return mapToResponse(saved, primaryCategoryId);
    }

    // ===================== Read =====================

    @Transactional(readOnly = true)
    @Cacheable(value = "product", key = "#id")
    public ProductResponse getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Product", id));
        return mapToResponse(product, resolvePrimaryCategoryId(id));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "product", key = "'slug:' + #slug")
    public ProductResponse getBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> BusinessException.notFound("Product", slug));
        return mapToResponse(product, resolvePrimaryCategoryId(product.getId()));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "'featured'")
    public List<ProductSummaryResponse> getFeatured() {
        return productRepository.findByIsActiveTrueAndIsFeaturedTrue(PageRequest.of(0, 12)).stream()
                .map(this::mapToSummary)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> search(String q, Long categoryId, Long brandId,
                                                       BigDecimal minPrice, BigDecimal maxPrice,
                                                       String sort, int page, int size) {
        Sort domainSort = resolveSort(sort);
        Pageable pageable = PageRequest.of(page, size, domainSort);
        Page<Product> products = productRepository.search(
                nullIfBlank(q), categoryId, brandId, minPrice, maxPrice, pageable);
        List<ProductSummaryResponse> content = products.getContent().stream()
                .map(this::mapToSummary)
                .collect(Collectors.toList());
        return PageResponse.of(content, page, size, products.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> getRelated(Long productId, int page, int size) {
        if (!productRepository.existsById(productId)) {
            throw BusinessException.notFound("Product", productId);
        }
        Page<Product> related = productRepository.findRelated(productId, PageRequest.of(page, size));
        List<ProductSummaryResponse> content = related.getContent().stream()
                .map(this::mapToSummary)
                .collect(Collectors.toList());
        return PageResponse.of(content, page, size, related.getTotalElements());
    }

    // ===================== Update =====================

    @Transactional
    @CacheEvict(value = {"products", "product"}, allEntries = true)
    public ProductResponse updateProduct(Long id, UpdateProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Product", id));

        if (request.getName() != null) product.setName(request.getName());
        if (request.getSlug() != null) {
            if (!product.getSlug().equals(request.getSlug()) && productRepository.existsBySlug(request.getSlug())) {
                throw BusinessException.alreadyExists("Product", "slug", request.getSlug());
            }
            product.setSlug(request.getSlug());
        }
        if (request.getDescription() != null) product.setDescription(request.getDescription());
        if (request.getShortDescription() != null) product.setShortDescription(request.getShortDescription());
        if (request.getPrice() != null) product.setPrice(request.getPrice());
        if (request.getComparePrice() != null) product.setComparePrice(request.getComparePrice());
        if (request.getCostPrice() != null) product.setCostPrice(request.getCostPrice());
        if (request.getWeightKg() != null) product.setWeightKg(request.getWeightKg());
        if (request.getIsActive() != null) product.setIsActive(request.getIsActive());
        if (request.getIsFeatured() != null) product.setIsFeatured(request.getIsFeatured());
        if (request.getSeoTitle() != null) product.setSeoTitle(request.getSeoTitle());
        if (request.getSeoDescription() != null) product.setSeoDescription(request.getSeoDescription());
        if (request.getMetaKeywords() != null) product.setMetaKeywords(request.getMetaKeywords());
        if (request.getBrandId() != null) product.setBrandId(request.getBrandId());

        Long primaryCategoryId = resolvePrimaryCategoryId(id);

        if (request.getCategoryIds() != null) {
            validateCategories(request.getCategoryIds(), request.getPrimaryCategoryId());
            productCategoryRepository.deleteByIdProductId(id);
            primaryCategoryId = request.getPrimaryCategoryId();
            for (Long categoryId : request.getCategoryIds()) {
                ProductCategory pc = ProductCategory.builder()
                        .id(new ProductCategoryId(id, categoryId))
                        .isPrimary(categoryId.equals(primaryCategoryId))
                        .product(product)
                        .build();
                productCategoryRepository.save(pc);
            }
        }

        if (request.getVariants() != null) {
            variantRepository.deleteByProductId(id);
            product.getVariants().clear();
            for (CreateProductRequest.VariantRequest vr : request.getVariants()) {
                ProductVariant variant = ProductVariant.builder()
                        .sku(vr.getSku())
                        .name(vr.getName())
                        .priceAdjustment(vr.getPriceAdjustment() != null ? vr.getPriceAdjustment() : BigDecimal.ZERO)
                        .weightAdjustment(vr.getWeightAdjustment() != null ? vr.getWeightAdjustment() : BigDecimal.ZERO)
                        .isActive(vr.getIsActive() != null ? vr.getIsActive() : true)
                        .build();
                product.addVariant(variant);
            }
        }

        if (request.getImages() != null) {
            imageRepository.deleteAll(imageRepository.findByProductIdOrderBySortOrderAsc(id));
            product.getImages().clear();
            for (CreateProductRequest.ImageRequest ir : request.getImages()) {
                ProductImage image = ProductImage.builder()
                        .variantId(ir.getVariantId())
                        .url(ir.getUrl())
                        .altText(ir.getAltText())
                        .sortOrder(ir.getSortOrder() != null ? ir.getSortOrder() : 0)
                        .isPrimary(ir.getIsPrimary() != null ? ir.getIsPrimary() : false)
                        .build();
                product.addImage(image);
            }
        }

        if (request.getAttributes() != null) {
            attributeRepository.deleteByProductId(id);
            product.getAttributes().clear();
            for (CreateProductRequest.AttributeRequest ar : request.getAttributes()) {
                ProductAttribute attribute = ProductAttribute.builder()
                        .name(ar.getName())
                        .value(ar.getValue())
                        .displayOrder(ar.getDisplayOrder() != null ? ar.getDisplayOrder() : 0)
                        .build();
                product.addAttribute(attribute);
            }
        }

        Product saved = productRepository.save(product);
        eventProducer.publishProductUpdated(saved, primaryCategoryId);
        log.info("Updated product: id={}", id);
        return mapToResponse(saved, primaryCategoryId);
    }

    // ===================== Delete =====================

    @Transactional
    @CacheEvict(value = {"products", "product"}, allEntries = true)
    public void deleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            throw BusinessException.notFound("Product", id);
        }
        productRepository.deleteById(id);
        eventProducer.publishProductDeleted(id);
        log.info("Deleted product: id={}", id);
    }

    // ===================== Helpers =====================

    private void validateCategories(List<Long> categoryIds, Long primaryCategoryId) {
        if (categoryIds == null || categoryIds.isEmpty()) return;
        for (Long categoryId : categoryIds) {
            if (!categoryRepository.existsById(categoryId)) {
                throw BusinessException.notFound("Category", categoryId);
            }
        }
        if (primaryCategoryId != null && !categoryIds.contains(primaryCategoryId)) {
            throw BusinessException.badRequest("Primary category must be one of the assigned categories");
        }
    }

    private Long resolvePrimaryCategoryId(Long productId) {
        return productCategoryRepository.findByIdProductId(productId).stream()
                .filter(ProductCategory::getIsPrimary)
                .map(pc -> pc.getId().getCategoryId())
                .findFirst()
                .orElse(null);
    }

    private Sort resolveSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by("createdAt").descending();
        }
        return switch (sort) {
            case "price_asc" -> Sort.by("price").ascending();
            case "price_desc" -> Sort.by("price").descending();
            case "name_asc" -> Sort.by("name").ascending();
            case "name_desc" -> Sort.by("name").descending();
            case "newest" -> Sort.by("createdAt").descending();
            default -> Sort.by("createdAt").descending();
        };
    }

    private String nullIfBlank(String q) {
        return (q == null || q.isBlank()) ? null : q;
    }

    private ProductSummaryResponse mapToSummary(Product product) {
        String primaryImage = product.getImages().stream()
                .filter(ProductImage::getIsPrimary)
                .map(ProductImage::getUrl)
                .findFirst()
                .orElse(product.getImages().stream()
                        .map(ProductImage::getUrl)
                        .findFirst()
                        .orElse(null));
        return ProductSummaryResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .slug(product.getSlug())
                .sku(product.getSku())
                .price(product.getPrice())
                .comparePrice(product.getComparePrice())
                .primaryImageUrl(primaryImage)
                .avgRating(product.getAvgRating())
                .reviewCount(product.getReviewCount())
                .isFeatured(product.getIsFeatured())
                .inStock(null) // populated by inventory-service projection, if available
                .createdAt(product.getCreatedAt())
                .build();
    }

    private ProductResponse mapToResponse(Product product, Long primaryCategoryId) {
        String brandName = Optional.ofNullable(product.getBrandId())
                .flatMap(brandRepository::findById)
                .map(Brand::getName)
                .orElse(null);

        List<ProductResponse.CategoryResponse> categories = productCategoryRepository
                .findByIdProductId(product.getId()).stream()
                .map(pc -> {
                    Long categoryId = pc.getId().getCategoryId();
                    String name = categoryRepository.findById(categoryId)
                            .map(Category::getName)
                            .orElse("Unknown");
                    String slug = categoryRepository.findById(categoryId)
                            .map(Category::getSlug)
                            .orElse(null);
                    return ProductResponse.CategoryResponse.builder()
                            .id(categoryId)
                            .name(name)
                            .slug(slug)
                            .isPrimary(pc.getIsPrimary())
                            .build();
                })
                .collect(Collectors.toList());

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
                        .map(v -> ProductResponse.VariantResponse.builder()
                                .id(v.getId())
                                .sku(v.getSku())
                                .name(v.getName())
                                .priceAdjustment(v.getPriceAdjustment())
                                .weightAdjustment(v.getWeightAdjustment())
                                .isActive(v.getIsActive())
                                .build())
                        .collect(Collectors.toList()))
                .images(product.getImages().stream()
                        .sorted(Comparator.comparingInt(ProductImage::getSortOrder))
                        .map(i -> ProductResponse.ImageResponse.builder()
                                .id(i.getId())
                                .url(i.getUrl())
                                .altText(i.getAltText())
                                .sortOrder(i.getSortOrder())
                                .isPrimary(i.getIsPrimary())
                                .variantId(i.getVariantId())
                                .build())
                        .collect(Collectors.toList()))
                .attributes(product.getAttributes().stream()
                        .sorted(Comparator.comparingInt(ProductAttribute::getDisplayOrder))
                        .map(a -> ProductResponse.AttributeResponse.builder()
                                .id(a.getId())
                                .name(a.getName())
                                .value(a.getValue())
                                .displayOrder(a.getDisplayOrder())
                                .build())
                        .collect(Collectors.toList()))
                .categories(categories)
                .build();
    }
}
