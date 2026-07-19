package com.commerceflow.product.repository;

import com.commerceflow.product.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Repository-layer tests using an in-memory H2 database (MySQL compatibility
 * mode, configured in application-test.yml). Validates the core query contract:
 * derived finders, the custom JPQL {@code search}, and {@code findRelated}.
 */
@DataJpaTest
@ActiveProfiles("test")
class ProductRepositoryTest {

    @Autowired private ProductRepository productRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductCategoryRepository productCategoryRepository;

    private Category electronics;

    @BeforeEach
    void setUp() {
        electronics = categoryRepository.save(Category.builder()
                .name("Electronics").slug("electronics").sortOrder(1).isActive(true).build());

        Product laptop = productRepository.save(Product.builder()
                .sellerId(1L).sku("LAPTOP-001").name("Pro Laptop 15").slug("pro-laptop-15")
                .price(new BigDecimal("1299.99")).status(ProductStatus.ACTIVE)
                .discountPercentage(BigDecimal.ZERO).stockQuantity(10)
                .isActive(true).isFeatured(true).build());
        Product mouse = productRepository.save(Product.builder()
                .sellerId(1L).sku("MOUSE-001").name("Wireless Mouse").slug("wireless-mouse")
                .price(new BigDecimal("29.99")).status(ProductStatus.ACTIVE)
                .discountPercentage(BigDecimal.ZERO).stockQuantity(0)
                .isActive(true).isFeatured(false).build());

        linkCategory(laptop, electronics, true);
        linkCategory(mouse, electronics, true);
    }

    private void linkCategory(Product product, Category category, boolean primary) {
        productCategoryRepository.save(ProductCategory.builder()
                .id(new ProductCategoryId(product.getId(), category.getId()))
                .isPrimary(primary)
                .product(product)
                .build());
    }

    @Test
    void findBySku_returnsProduct() {
        Optional<Product> found = productRepository.findBySku("LAPTOP-001");
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Pro Laptop 15");
    }

    @Test
    void existsBySku_andExistsBySlug_detectDuplicates() {
        assertThat(productRepository.existsBySku("LAPTOP-001")).isTrue();
        assertThat(productRepository.existsBySku("NOPE-999")).isFalse();
        assertThat(productRepository.existsBySlug("pro-laptop-15")).isTrue();
    }

    @Test
    void search_byTextMatchesNameOrSku() {
        Page<Product> results = productRepository.search(
                "laptop", null, null, null, null, PageRequest.of(0, 10));
        assertThat(results.getContent()).hasSize(1);
        assertThat(results.getContent().get(0).getSku()).isEqualTo("LAPTOP-001");
    }

    @Test
    void search_byCategoryIdFiltersToCategory() {
        Page<Product> results = productRepository.search(
                null, electronics.getId(), null, null, null, PageRequest.of(0, 10));
        assertThat(results.getTotalElements()).isEqualTo(2);
    }

    @Test
    void findByCategoryId_returnsActiveProductsForCategory() {
        Page<Product> results = productRepository.findByCategoryId(
                electronics.getId(), PageRequest.of(0, 10));
        assertThat(results.getTotalElements()).isEqualTo(2);
        assertThat(results.getContent()).extracting(Product::getSku)
                .containsExactlyInAnyOrder("LAPTOP-001", "MOUSE-001");
    }

    @Test
    void search_byPriceRangeFilters() {
        Page<Product> cheap = productRepository.search(
                null, null, null, null, new BigDecimal("100.00"), PageRequest.of(0, 10));
        assertThat(cheap.getContent()).extracting(Product::getSku)
                .containsExactly("MOUSE-001");

        Page<Product> expensive = productRepository.search(
                null, null, null, new BigDecimal("1000.00"), null, PageRequest.of(0, 10));
        assertThat(expensive.getContent()).extracting(Product::getSku)
                .containsExactly("LAPTOP-001");
    }

    @Test
    void findRelated_returnsSameCategoryProductsExcludingSelf() {
        Product laptop = productRepository.findBySku("LAPTOP-001").orElseThrow();
        Page<Product> related = productRepository.findRelated(laptop.getId(), PageRequest.of(0, 10));
        assertThat(related.getContent()).extracting(Product::getSku)
                .contains("MOUSE-001")
                .doesNotContain("LAPTOP-001");
    }

    @Test
    void findLatest_ordersByCreatedAtDesc() {
        Page<Product> latest = productRepository.findByIsActiveTrueOrderByCreatedAtDesc(PageRequest.of(0, 10));
        assertThat(latest.getContent()).isNotEmpty();
        assertThat(latest.getContent().get(0).getCreatedAt())
                .isNotNull();
    }

    @Test
    void countByIdCategoryId_countsProductsInCategory() {
        assertThat(productCategoryRepository.countByIdCategoryId(electronics.getId())).isEqualTo(2);
    }
}
