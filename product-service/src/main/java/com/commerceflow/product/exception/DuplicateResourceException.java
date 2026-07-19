package com.commerceflow.product.exception;

import com.commerceflow.common.exception.BusinessException;

/**
 * Thrown when creating or updating a resource would violate a uniqueness
 * constraint (e.g. a duplicate SKU, slug, or category name).
 *
 * <p>Extends the shared {@link BusinessException} so it is handled by
 * common-lib's {@code GlobalExceptionHandler} and mapped to HTTP 409 (Conflict)
 * with the standard {@code ApiResponse} error body. The message format matches
 * the legacy {@code BusinessException.alreadyExists(...)} factory so existing
 * callers and tests see identical text.
 */
public class DuplicateResourceException extends BusinessException {

    /**
     * Build a "duplicate" error for the given resource, field, and value.
     *
     * @param resource the human-readable resource name, e.g. {@code "Product"}
     * @param field    the field whose value collides, e.g. {@code "sku"}
     * @param value    the colliding value
     */
    public DuplicateResourceException(String resource, String field, Object value) {
        super("ALREADY_EXISTS", resource + " already exists with " + field + ": " + value, 409);
    }
}
