package com.commerceflow.product.security;

import com.commerceflow.common.exception.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Helper to read the authenticated principal from the {@link SecurityContextHolder}.
 *
 * <p>The {@link JwtAuthenticationFilter} stores the resolved {@code userId} as
 * the authentication principal and a single {@code ROLE_<role>} authority.
 */
public final class SecurityUtils {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_SELLER = "SELLER";
    public static final String ROLE_CUSTOMER = "CUSTOMER";

    private SecurityUtils() {}

    /** The authenticated user's id, or empty if anonymous. */
    public static Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof Long id) return id;
        if (principal instanceof Number n) return n.longValue();
        if (principal instanceof String s) {
            try { return Long.valueOf(s); } catch (NumberFormatException ignored) { }
        }
        return null;
    }

    /** Require an authenticated user id or throw 401. */
    public static Long requireUserId() {
        Long id = currentUserId();
        if (id == null) {
            throw BusinessException.unauthorized("Authentication is required");
        }
        return id;
    }

    public static String currentRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst()
                .orElse(null);
    }

    public static boolean isAdmin() {
        return ROLE_ADMIN.equals(currentRole());
    }

    public static boolean isSeller() {
        return ROLE_SELLER.equals(currentRole());
    }

    public static boolean isCustomer() {
        return ROLE_CUSTOMER.equals(currentRole());
    }
}
