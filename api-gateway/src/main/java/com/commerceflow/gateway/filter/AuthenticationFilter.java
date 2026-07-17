package com.commerceflow.gateway.filter;

import com.commerceflow.common.security.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Gateway filter that validates JWT tokens on protected routes.
 * Adds user context headers to downstream requests.
 */
@Slf4j
@Component
public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    private final JwtUtil jwtUtil;
    private final List<String> openEndpoints = List.of(
            "/auth/signup",
            "/auth/login",
            "/auth/refresh",
            "/auth/forgot-password",
            "/auth/reset-password",
            "/auth/verify-email",
            "/auth/public-key",
            "/products",
            "/products/search",
            "/categories",
            "/brands",
            "/reviews/product"
    );

    public AuthenticationFilter(@Value("${app.jwt.secret}") String jwtSecret,
                                @Value("${app.jwt.access-token-expiration-ms:900000}") long accessExp) {
        super(Config.class);
        this.jwtUtil = new JwtUtil(jwtSecret, accessExp, accessExp);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String path = request.getURI().getPath();

            // Allow open endpoints without authentication
            if (isOpenEndpoint(path)) {
                return chain.filter(exchange);
            }

            // Check for Authorization header
            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
                return onError(exchange, "Missing or invalid Authorization header", HttpStatus.UNAUTHORIZED);
            }

            String token = authHeader.substring(7);

            // Validate token
            if (!jwtUtil.validateToken(token)) {
                return onError(exchange, "Invalid or expired token", HttpStatus.UNAUTHORIZED);
            }

            // Extract user info and add to request headers
            Long userId = jwtUtil.extractUserId(token);
            String email = jwtUtil.extractSubject(token);
            String role = jwtUtil.extractRole(token);

            ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                    .header("X-User-Id", String.valueOf(userId))
                    .header("X-User-Email", email)
                    .header("X-User-Role", role)
                    .header("X-Correlation-Id", exchange.getRequest().getHeaders().getFirst("X-Correlation-Id"))
                    .build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        };
    }

    private boolean isOpenEndpoint(String path) {
        // Normalize: the gateway sees full paths like /api/products; the open-endpoint
        // list is stored without the /api prefix, so strip it before comparing.
        String normalized = path.startsWith("/api") ? path.substring(4) : path;
        // Exact matches
        if (openEndpoints.contains(normalized)) return true;
        // Pattern matches for GET /products/{id}, GET /categories/{id}, etc.
        return normalized.matches("^/products/\\d+$") ||
               normalized.matches("^/categories/\\d+$") ||
               normalized.matches("^/brands/\\d+$") ||
               normalized.matches("^/products/slug/.*$") ||
               normalized.matches("^/categories/.*$") ||
               normalized.matches("^/brands/.*$") ||
               normalized.matches("^/reviews/product/\\d+$");
    }

    private Mono<Void> onError(ServerWebExchange exchange, String message, HttpStatus status) {
        log.warn("Authentication failed: {} - {}", message, exchange.getRequest().getURI());
        exchange.getResponse().setStatusCode(status);
        return exchange.getResponse().setComplete();
    }

    public static class Config {
    }
}
