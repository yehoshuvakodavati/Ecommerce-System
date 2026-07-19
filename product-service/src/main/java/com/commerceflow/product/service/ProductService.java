package com.commerceflow.product.service;

import com.commerceflow.common.dto.PageResponse;
import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.product.dto.CreateProductRequest;
import com.commerceflow.product.dto.ProductResponse;
import com.commerceflow.product.dto.ProductSummaryResponse;
import com.commerceflow.product.dto.UpdateProductRequest;
import com.commerceflow.product.entity.*;
import com.commerceflow.product.kafka.ProductEventProducer;
import com.commerceflow.product.mapper.ProductMapper;
import com.commerceflow.product.repository.*;
import com.commerceflow.product.security.SecurityUtils;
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
    private final ProductMapper productMapper;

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

        // Security: a SELLER may only create products for themselves; only ADMIN
        // may set an arbitrary sellerId. Prevents cross-seller spoofing.
        Long sellerId = request.getSellerId();
        Long currentUser = SecurityUtils.currentUserId();
        if (SecurityUtils.isSeller() && currentUser != null && !currentUser.equals(sellerId)) {
            throw BusinessException.forbidden("Sellers may only create products for their own account");
        }

        Product product = Product.builder()
                .sellerId(sellerId)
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
                .status(request.getStatus() != null ? request.getStatus() : ProductStatus.ACTIVE)
                .discountPercentage(request.getDiscountPercentage() != null ? request.getDiscountPercentage() : BigDecimal.ZERO)
                .stockQuantity(request.getStockQuantity() != null ? request.getStockQuantity() : 0)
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
        return productMapper.toResponse(saved, primaryCategoryId);
    }

    // ===================== Read =====================

    @Transactional(readOnly = true)
    @Cacheable(value = "product", key = "#id")
    public ProductResponse getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Product", id));
        return productMapper.toResponse(product, resolvePrimaryCategoryId(id));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "product", key = "'slug:' + #slug")
    public ProductResponse getBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> BusinessException.notFound("Product", slug));
        return productMapper.toResponse(product, resolvePrimaryCategoryId(product.getId()));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "'featured'")
    public List<ProductSummaryResponse> getFeatured() {
        return productRepository.findByIsActiveTrueAndIsFeaturedTrue(PageRequest.of(0, 12)).stream()
                .map(productMapper::toSummary)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "'latest'")
    public List<ProductSummaryResponse> getLatest() {
        return productRepository.findByIsActiveTrueOrderByCreatedAtDesc(PageRequest.of(0, 12)).stream()
                .map(productMapper::toSummary)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> search(String q, Long categoryId, Long brandId,
                                                       BigDecimal minPrice, BigDecimal maxPrice,
                                                       Boolean inStockOnly,
                                                       String sort, int page, int size) {
        Sort domainSort = resolveSort(sort);
        Pageable pageable = PageRequest.of(page, size, domainSort);
        Page<Product> products = productRepository.search(
                nullIfBlank(q), categoryId, brandId, minPrice, maxPrice, pageable);
        List<ProductSummaryResponse> content = products.getContent().stream()
                .map(productMapper::toSummary)
                .filter(s -> inStockOnly == null || !inStockOnly || Boolean.TRUE.equals(s.getInStock()))
                .collect(Collectors.toList());
        return PageResponse.of(content, page, size, products.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> getByCategory(Long categoryId, int page, int size) {
        if (!categoryRepository.existsById(categoryId)) {
            throw BusinessException.notFound("Category", categoryId);
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Product> products = productRepository.search(null, categoryId, null, null, null, pageable);
        List<ProductSummaryResponse> content = products.getContent().stream()
                .map(productMapper::toSummary)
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
                .map(productMapper::toSummary)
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
        if (request.getStatus() != null) product.setStatus(request.getStatus());
        if (request.getDiscountPercentage() != null) product.setDiscountPercentage(request.getDiscountPercentage());
        if (request.getStockQuantity() != null) product.setStockQuantity(request.getStockQuantity());
        if (request.getIsActive() != null) product.setIsActive(request.getIsActive());
        if (request.getIsFeatured() != null) product.setIsFeatured(request.getIsFeatured());
        if (request.getSeoTitle() != null) product.setSeoTitle(request.getSeoTitle());
        if (request.getSeoDescription() != null) product.setSeoDescription(request.getSeoDescription());
        if (request.getMetaKeywords() != null) product.setMetaKeywords(request.getMetaKeywords());
        if (request.getBrandId() != null) product.setBrandId(request.getBrandId());

        // Recompute status from stock if the caller set stock but not status: a
        // non-positive stock flips ACTIVE products to OUT_OF_STOCK automatically.
        if (request.getStockQuantity() != null && request.getStatus() == null
                && product.getStatus() == ProductStatus.ACTIVE
                && request.getStockQuantity() <= 0) {
            product.setStatus(ProductStatus.OUT_OF_STOCK);
        }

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
        return productMapper.toResponse(saved, primaryCategoryId);
    }

    // ===================== Inventory projection (Kafka-driven) =====================

    /**
     * Update the denormalized {@code stockQuantity} / {@code status} from an
     * inventory-service event. Called by {@link com.commerceflow.product.kafka.InventoryConsumer}.
     * The single source of truth for stock is inventory-service; this keeps the
     * catalog's cached projection in sync so "in stock?" and availability filters
     * work without a cross-service call.
     */
    @Transactional
    @CacheEvict(value = {"products", "product"}, allEntries = true)
    public void applyInventoryUpdate(Long productId, Integer quantityAvailable) {
        productRepository.findById(productId).ifPresent(product -> {
            if (quantityAvailable != null) {
                product.setStockQuantity(quantityAvailable);
                // Only flip ACTIVE <-> OUT_OF_STOCK automatically; never override
                // a deliberate DISCONTINUED status from an inventory event.
                if (quantityAvailable <= 0 && product.getStatus() == ProductStatus.ACTIVE) {
                    product.setStatus(ProductStatus.OUT_OF_STOCK);
                } else if (quantityAvailable > 0 && product.getStatus() == ProductStatus.OUT_OF_STOCK) {
                    product.setStatus(ProductStatus.ACTIVE);
                }
                productRepository.save(product);
                log.info("Applied inventory update: productId={}, stock={}, status={}",
                        productId, quantityAvailable, product.getStatus());
            }
        });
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
            case "discount_desc" -> Sort.by("discountPercentage").descending();
            default -> Sort.by("createdAt").descending();
        };
    }

    private String nullIfBlank(String q) {
        return (q == null || q.isBlank()) ? null : q;
    }
}
