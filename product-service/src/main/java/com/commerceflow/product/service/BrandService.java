package com.commerceflow.product.service;

import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.product.dto.BrandResponse;
import com.commerceflow.product.dto.CreateBrandRequest;
import com.commerceflow.product.entity.Brand;
import com.commerceflow.product.repository.BrandRepository;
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
public class BrandService {

    private final BrandRepository brandRepository;

    @Transactional
    public BrandResponse createBrand(CreateBrandRequest request) {
        if (brandRepository.existsBySlug(request.getSlug())) {
            throw BusinessException.alreadyExists("Brand", "slug", request.getSlug());
        }
        Brand brand = Brand.builder()
                .name(request.getName())
                .slug(request.getSlug())
                .description(request.getDescription())
                .logoUrl(request.getLogoUrl())
                .website(request.getWebsite())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();
        Brand saved = brandRepository.save(brand);
        log.info("Created brand: id={}, slug={}", saved.getId(), saved.getSlug());
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "brands", key = "'all'")
    public List<BrandResponse> listBrands() {
        return brandRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "brand", key = "#slug")
    public BrandResponse getBySlug(String slug) {
        Brand brand = brandRepository.findBySlug(slug)
                .orElseThrow(() -> BusinessException.notFound("Brand", slug));
        return mapToResponse(brand);
    }

    @Transactional
    @CacheEvict(value = {"brands", "brand"}, allEntries = true)
    public BrandResponse updateBrand(Long id, CreateBrandRequest request) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Brand", id));
        brand.setName(request.getName());
        brand.setSlug(request.getSlug());
        brand.setDescription(request.getDescription());
        brand.setLogoUrl(request.getLogoUrl());
        brand.setWebsite(request.getWebsite());
        if (request.getIsActive() != null) {
            brand.setIsActive(request.getIsActive());
        }
        log.info("Updated brand: id={}", id);
        return mapToResponse(brand);
    }

    @Transactional
    @CacheEvict(value = {"brands", "brand"}, allEntries = true)
    public void deleteBrand(Long id) {
        if (!brandRepository.existsById(id)) {
            throw BusinessException.notFound("Brand", id);
        }
        brandRepository.deleteById(id);
        log.info("Deleted brand: id={}", id);
    }

    private BrandResponse mapToResponse(Brand brand) {
        return BrandResponse.builder()
                .id(brand.getId())
                .name(brand.getName())
                .slug(brand.getSlug())
                .description(brand.getDescription())
                .logoUrl(brand.getLogoUrl())
                .website(brand.getWebsite())
                .isActive(brand.getIsActive())
                .build();
    }
}
