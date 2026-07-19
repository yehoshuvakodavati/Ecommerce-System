package com.commerceflow.product.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Stores product images in object storage and returns a publicly addressable URL.
 *
 * <p>Implementation lives in {@link com.commerceflow.product.service.impl.ImageStorageServiceImpl}.
 */
public interface ImageStorageService {

    /**
     * Upload a single image and return its public URL.
     *
     * @param file the uploaded multipart file
     * @return the object URL (endpoint/bucket/key)
     */
    String uploadImage(MultipartFile file);
}
