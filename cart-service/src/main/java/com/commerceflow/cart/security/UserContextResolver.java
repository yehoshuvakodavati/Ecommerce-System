package com.commerceflow.cart.security;

import com.commerceflow.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Reads the authenticated user context forwarded by the API Gateway.
 * The gateway validates the JWT and adds {@code X-User-Id}, {@code X-User-Email},
 * and {@code X-User-Role} headers. Downstream services must trust these headers
 * rather than re-validating the JWT or accepting a client-supplied userId.
 */
@Component
public class UserContextResolver {

    public Long requireUserId(HttpServletRequest request) {
        String header = request.getHeader("X-User-Id");
        if (header == null || header.isBlank()) {
            throw BusinessException.unauthorized("Authenticated user required");
        }
        try {
            return Long.valueOf(header);
        } catch (NumberFormatException e) {
            throw BusinessException.unauthorized("Invalid user context");
        }
    }

    public String getUserIdHeader(HttpServletRequest request) {
        return request.getHeader("X-User-Id");
    }
}
