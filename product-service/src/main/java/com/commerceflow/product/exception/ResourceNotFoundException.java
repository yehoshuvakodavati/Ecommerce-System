package com.commerceflow.product.exception;

import com.commerceflow.common.exception.BusinessException;

/**
 * Thrown when a requested domain resource (product, category, brand, ...)
 * does not exist.
 *
 * <p>Extends the shared {@link BusinessException} so it is handled by
 * common-lib's {@code GlobalExceptionHandler} and mapped to HTTP 404 with the
 * standard {@code ApiResponse} error body. Using a dedicated type (instead of
 * the {@code BusinessException.notFound(...)} factory) makes the intent explicit
 * at every throw site and lets callers catch "not found" specifically.
 */
public class ResourceNotFoundException extends BusinessException {

    /**
     * Build a "not found" error for the given resource type and identifier.
     *
     * @param resource the human-readable resource name, e.g. {@code "Product"}
     * @param id       the identifier that was looked up
     */
    public ResourceNotFoundException(String resource, Object id) {
        super("NOT_FOUND", resource + " not found with id: " + id, 404);
    }
}
