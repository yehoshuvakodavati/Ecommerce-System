package com.commerceflow.product.controller;

import com.commerceflow.common.dto.ApiResponse;
import com.commerceflow.product.service.ImageStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * Image upload endpoint for the product catalog.
 *
 * <p>Admins/Sellers upload raw image bytes; the service stores them in MinIO
 * and returns the object URL, which the client then attaches to a product via
 * the create/update product endpoints. This keeps product creation decoupled
 * from binary storage.
 */
@Slf4j
@RestController
@RequestMapping("/products/images")
@RequiredArgsConstructor
public class ImageUploadController {

    private final ImageStorageService imageStorageService;

    @PostMapping(consumes = "multipart/form-data")
    @PreAuthorize("hasAnyRole('ADMIN','SELLER')")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadImage(
            @RequestParam("file") MultipartFile file) {
        log.info("Image upload request: name={}, size={}", file.getOriginalFilename(), file.getSize());
        String url = imageStorageService.uploadImage(file);
        return ResponseEntity.ok(ApiResponse.success(Map.of("url", url), "Image uploaded successfully"));
    }
}
