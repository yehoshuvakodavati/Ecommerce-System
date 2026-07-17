package com.commerceflow.notification.security;

import com.commerceflow.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Reads the authenticated user id forwarded by the API Gateway as the
 * {@code X-User-Id} header. The gateway validates the JWT; downstream
 * services trust this header rather than re-validating the token.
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
