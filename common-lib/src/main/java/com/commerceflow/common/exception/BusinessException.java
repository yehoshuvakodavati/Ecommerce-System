package com.commerceflow.common.exception;

import lombok.Getter;

/**
 * Base exception for business logic errors.
 * Maps to appropriate HTTP status codes via global exception handlers.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final String errorCode;
    private final int statusCode;

    public BusinessException(String message) {
        super(message);
        this.errorCode = "BUSINESS_ERROR";
        this.statusCode = 400;
    }

    public BusinessException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.statusCode = 400;
    }

    public BusinessException(String errorCode, String message, int statusCode) {
        super(message);
        this.errorCode = errorCode;
        this.statusCode = statusCode;
    }

    public static BusinessException notFound(String resource, Object id) {
        return new BusinessException(
                "NOT_FOUND",
                resource + " not found with id: " + id,
                404
        );
    }

    public static BusinessException alreadyExists(String resource, String field, Object value) {
        return new BusinessException(
                "ALREADY_EXISTS",
                resource + " already exists with " + field + ": " + value,
                409
        );
    }

    public static BusinessException unauthorized(String message) {
        return new BusinessException("UNAUTHORIZED", message, 401);
    }

    public static BusinessException forbidden(String message) {
        return new BusinessException("FORBIDDEN", message, 403);
    }

    public static BusinessException conflict(String message) {
        return new BusinessException("CONFLICT", message, 409);
    }

    public static BusinessException badRequest(String message) {
        return new BusinessException("BAD_REQUEST", message, 400);
    }

    public static BusinessException insufficientStock(Long productId, int requested, int available) {
        return new BusinessException(
                "INSUFFICIENT_STOCK",
                String.format("Product %d: requested %d but only %d available", productId, requested, available),
                422
        );
    }

    public static BusinessException paymentFailed(String reason) {
        return new BusinessException("PAYMENT_FAILED", "Payment failed: " + reason, 402);
    }
}
