package com.commerceflow.product.config;

import com.commerceflow.common.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Constructs the shared {@link JwtUtil} used for defense-in-depth JWT
 * validation inside product-service.
 *
 * <p>The API Gateway is the primary authentication authority: it validates the
 * JWT and forwards {@code X-User-Id} / {@code X-User-Email} / {@code X-User-Role}
 * headers. Product-service additionally validates the bearer token locally
 * using the same HS256 secret so that direct (non-gateway) access is still
 * protected. The secret must match the auth-service / gateway secret.
 */
@Configuration
public class JwtConfig {

    @Bean
    public JwtUtil jwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-expiration-ms:900000}") long accessExp) {
        // Refresh expiration is unused here (product-service never mints tokens);
        // pass the access expiration for both slots.
        return new JwtUtil(secret, accessExp, accessExp);
    }
}
