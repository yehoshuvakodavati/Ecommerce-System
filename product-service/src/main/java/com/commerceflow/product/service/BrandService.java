package com.commerceflow.product.service;

import com.commerceflow.product.dto.BrandResponse;
import com.commerceflow.product.dto.CreateBrandRequest;

import java.util.List;

/**
 * Catalog operations for product brands.
 *
 * <p>Implementation lives in {@link com.commerceflow.product.service.impl.BrandServiceImpl}.
 */
public interface BrandService {

    BrandResponse createBrand(CreateBrandRequest request);

    List<BrandResponse> listBrands();

    BrandResponse getBySlug(String slug);

    BrandResponse updateBrand(Long id, CreateBrandRequest request);

    void deleteBrand(Long id);
}
