package com.commerceflow.product.service;

import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.product.dto.CreateProductRequest;
import com.commerceflow.product.dto.ProductSummaryResponse;
import com.commerceflow.product.entity.Product;
import com.commerceflow.product.entity.ProductStatus;
import com.commerceflow.product.kafka.ProductEventProducer;
import com.commerceflow.product.mapper.ProductMapper;
import com.commerceflow.product.repository.*;
import com.commerceflow.product.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ProductServiceImpl} business rules (no Spring context).
 * Repositories and collaborators are mocked; the mapper is also mocked to keep
 * these tests focused on orchestration and rules, not mapping.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private ProductVariantRepository variantRepository;
    @Mock private ProductImageRepository imageRepository;
    @Mock private ProductAttributeRepository attributeRepository;
    @Mock private ProductCategoryRepository productCategoryRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private ProductEventProducer eventProducer;
    @Mock private ProductMapper productMapper;

    @InjectMocks private ProductServiceImpl productService;

    @Test
    void createProduct_rejectsDuplicateSku() {
        CreateProductRequest req = baseRequest();
        when(productRepository.existsBySku(req.getSku())).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createProduct_rejectsUnknownCategory() {
        CreateProductRequest req = baseRequest();
        req.setCategoryIds(List.of(99L));
        req.setPrimaryCategoryId(99L);
        when(productRepository.existsBySku(any())).thenReturn(false);
        when(productRepository.existsBySlug(any())).thenReturn(false);
        when(categoryRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> productService.createProduct(req))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void deleteProduct_rejectsWhenNotFound() {
        when(productRepository.existsById(1L)).thenReturn(false);
        assertThatThrownBy(() -> productService.deleteProduct(1L))
                .isInstanceOf(BusinessException.class);
        verify(productRepository, never()).deleteById(anyLong());
    }

    @Test
    void deleteProduct_publishesDeletedEvent() {
        when(productRepository.existsById(1L)).thenReturn(true);
        productService.deleteProduct(1L);
        verify(productRepository).deleteById(1L);
        verify(eventProducer).publishProductDeleted(1L);
    }

    @Test
    void applyInventoryUpdate_flipsStatusToOutOfStockAtZero() {
        Product product = Product.builder()
                .id(1L).sku("X").name("X").slug("x").price(BigDecimal.TEN)
                .status(ProductStatus.ACTIVE).stockQuantity(5).build();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        productService.applyInventoryUpdate(1L, 0);

        assertThat(product.getStockQuantity()).isZero();
        assertThat(product.getStatus()).isEqualTo(ProductStatus.OUT_OF_STOCK);
    }

    @Test
    void applyInventoryUpdate_doesNotOverrideDiscontinued() {
        Product product = Product.builder()
                .id(1L).sku("X").name("X").slug("x").price(BigDecimal.TEN)
                .status(ProductStatus.DISCONTINUED).stockQuantity(0).build();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.applyInventoryUpdate(1L, 50);

        // Discontinued is never auto-reverted by inventory events.
        assertThat(product.getStatus()).isEqualTo(ProductStatus.DISCONTINUED);
    }

    @Test
    void applyInventoryUpdate_ignoresUnknownProduct() {
        when(productRepository.findById(404L)).thenReturn(Optional.empty());
        productService.applyInventoryUpdate(404L, 10);
        verify(productRepository, never()).save(any());
    }

    @Test
    void getLatest_mapsToSummaries() {
        Product p = Product.builder().id(1L).sku("X").name("X").slug("x")
                .price(BigDecimal.TEN).status(ProductStatus.ACTIVE).build();
        when(productRepository.findByIsActiveTrueOrderByCreatedAtDesc(any()))
                .thenReturn(new PageImpl<>(List.of(p), PageRequest.of(0, 12), 1));
        when(productMapper.toSummary(p)).thenReturn(ProductSummaryResponse.builder().id(1L).build());

        List<ProductSummaryResponse> latest = productService.getLatest();
        assertThat(latest).hasSize(1);
        assertThat(latest.get(0).getId()).isEqualTo(1L);
    }

    private CreateProductRequest baseRequest() {
        return CreateProductRequest.builder()
                .sellerId(1L).sku("LAPTOP-001").name("Pro Laptop").slug("pro-laptop")
                .price(new BigDecimal("1299.99")).build();
    }
}
