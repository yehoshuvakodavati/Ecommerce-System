package com.commerceflow.product.service;

import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.product.config.MinioConfig;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Stores product images in MinIO (S3-compatible) and returns a public URL.
 *
 * <p>Object keys are namespaced by date + random UUID to avoid collisions and
 * spread objects across "folders". The returned URL is the MinIO endpoint +
 * bucket + key; in production this would be a CDN URL.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImageStorageService {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif");

    private final MinioConfig minioConfig;
    private final io.minio.MinioClient minioClient;

    /**
     * Upload a single image and return its public URL.
     *
     * @param file the uploaded multipart file
     * @return the object URL (endpoint/bucket/key)
     */
    public String uploadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("Image file is required");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw BusinessException.badRequest("Unsupported image type. Allowed: JPEG, PNG, WEBP, GIF.");
        }

        String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "image";
        String extension = extractExtension(original);
        String datePart = LocalDate.now().toString(); // yyyy-MM-dd
        String key = "products/" + datePart + "/" + UUID.randomUUID() + extension;

        try (InputStream is = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .object(key)
                    .stream(is, file.getSize(), -1)
                    .contentType(contentType)
                    .build());
            String url = minioConfig.getBucket() + "/" + key;
            log.info("Uploaded image to MinIO: {}", key);
            return url;
        } catch (Exception e) {
            log.error("Failed to upload image to MinIO", e);
            throw BusinessException.badRequest("Image upload failed: " + e.getMessage());
        }
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return (dot >= 0) ? filename.substring(dot).toLowerCase(Locale.ROOT) : "";
    }
}
