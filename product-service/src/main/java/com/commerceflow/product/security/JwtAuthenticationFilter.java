package com.commerceflow.product.security;

import com.commerceflow.common.security.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Defense-in-depth authentication filter for product-service.
 *
 * <p>Resolution order (first match wins):
 * <ol>
 *   <li><b>Bearer JWT</b> — if an {@code Authorization: Bearer <token>} header
 *       is present, validate it locally with {@link JwtUtil} (same HS256 secret
 *       as auth-service/gateway) and extract {@code userId / email / role}.</li>
 *   <li><b>Gateway headers</b> — else if the API Gateway has already validated
 *       the request and forwarded {@code X-User-Id} / {@code X-User-Email} /
 *       {@code X-User-Role}, trust those (the gateway is the authority).</li>
 *   <li><b>Anonymous</b> — no SecurityContext is set; public read endpoints
 *       still work, and {@code @PreAuthorize} on write endpoints rejects with
 *       401/403.</li>
 * </ol>
 *
 * <p>The resolved identity is placed in the {@link SecurityContextHolder} as a
 * {@link UsernamePasswordAuthenticationToken} with a {@code ROLE_<role>}
 * authority so that {@code @PreAuthorize("hasRole('ADMIN')")} works.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_EMAIL = "X-User-Email";
    private static final String HEADER_USER_ROLE = "X-User-Role";

    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        try {
            AuthIdentity identity = resolveFromBearer(request);
            if (identity == null) {
                identity = resolveFromGatewayHeaders(request);
            }
            if (identity != null) {
                setAuthentication(identity, request);
            }
        } catch (Exception ex) {
            log.error("Could not set authentication in security context", ex);
        }
        filterChain.doFilter(request, response);
    }

    /** Validate the bearer token locally (defense-in-depth). */
    private AuthIdentity resolveFromBearer(HttpServletRequest request) {
        String header = request.getHeader(org.springframework.http.HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(header) || !header.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = header.substring(BEARER_PREFIX.length());
        if (!jwtUtil.validateToken(token)) {
            log.warn("Invalid or expired bearer token");
            return null;
        }
        Long userId = jwtUtil.extractUserId(token);
        String email = jwtUtil.extractSubject(token);
        String role = jwtUtil.extractRole(token);
        return new AuthIdentity(userId, email, role);
    }

    /** Trust identity already validated and forwarded by the API Gateway. */
    private AuthIdentity resolveFromGatewayHeaders(HttpServletRequest request) {
        String userIdHeader = request.getHeader(HEADER_USER_ID);
        String role = request.getHeader(HEADER_USER_ROLE);
        if (!StringUtils.hasText(userIdHeader) || !StringUtils.hasText(role)) {
            return null;
        }
        Long userId;
        try {
            userId = Long.valueOf(userIdHeader);
        } catch (NumberFormatException ex) {
            log.warn("Malformed X-User-Id header: {}", userIdHeader);
            return null;
        }
        String email = request.getHeader(HEADER_USER_EMAIL);
        return new AuthIdentity(userId, email, role);
    }

    private void setAuthentication(AuthIdentity identity, HttpServletRequest request) {
        SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + identity.role());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(identity.userId(), null, List.of(authority));
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    /** Internal resolved identity carrier. */
    private record AuthIdentity(Long userId, String email, String role) {}
}
