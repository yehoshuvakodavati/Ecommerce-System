package com.commerceflow.payment.security;

import com.commerceflow.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Reads the authenticated user context forwarded by the API Gateway
 * ({@code X-User-Id} header). Downstream services trust this header rather
 * than re-validating the JWT or accepting a client-supplied userId.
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
}
