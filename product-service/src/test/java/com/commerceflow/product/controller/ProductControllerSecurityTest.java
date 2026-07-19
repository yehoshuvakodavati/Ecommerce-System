package com.commerceflow.product.controller;

import com.commerceflow.common.dto.PageResponse;
import com.commerceflow.product.config.JwtConfig;
import com.commerceflow.product.config.SecurityConfig;
import com.commerceflow.product.dto.ProductSummaryResponse;
import com.commerceflow.product.security.JwtAuthenticationFilter;
import com.commerceflow.product.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Slice test for {@link ProductController} focused on the security rules:
 * read endpoints are public, write endpoints require ADMIN/SELLER roles.
 * Uses {@link WithMockUser} to simulate authenticated identities.
 *
 * <p>{@link JwtConfig} + {@link SecurityConfig} + {@link JwtAuthenticationFilter}
 * are imported explicitly because {@code @WebMvcTest} only loads the web slice
 * by default; the security chain and its {@code JwtUtil} dependency must be
 * present for the role-based assertions to be meaningful.
 */
@WebMvcTest(ProductController.class)
@ActiveProfiles("test")
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationFilter.class})
class ProductControllerSecurityTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean private ProductService productService;

    @Test
    void getProducts_isPublic() throws Exception {
        when(productService.search(any(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(List.<ProductSummaryResponse>of(), 0, 20, 0));

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk());
    }

    @Test
    void getLatest_isPublic() throws Exception {
        when(productService.getLatest()).thenReturn(List.of());
        mockMvc.perform(get("/products/latest"))
                .andExpect(status().isOk());
    }

    @Test
    void createProduct_withoutAuth_isRejected() throws Exception {
        // Anonymous access to a protected write endpoint must be rejected.
        // Spring Security returns 403 (no entry point configured) or 401 —
        // either is an acceptable "not allowed" signal here.
        mockMvc.perform(post("/products")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void createProduct_asCustomer_isForbidden() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SELLER")
    void createProduct_asSeller_isAllowed() throws Exception {
        // Seller passes the role gate; the service is mocked so a 201 is returned.
        when(productService.createProduct(any())).thenReturn(
                com.commerceflow.product.dto.ProductResponse.builder()
                        .id(1L).sku("SKU-1").name("Name").build());
        mockMvc.perform(post("/products")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isCreated());
    }

    private com.commerceflow.product.dto.CreateProductRequest validCreateRequest() {
        return com.commerceflow.product.dto.CreateProductRequest.builder()
                .sellerId(1L).sku("SKU-1").name("Name").slug("slug")
                .price(new BigDecimal("9.99")).build();
    }
}
