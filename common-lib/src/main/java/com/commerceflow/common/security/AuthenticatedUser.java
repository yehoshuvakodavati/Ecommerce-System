package com.commerceflow.common.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Represents an authenticated user extracted from a JWT token.
 * Passed through request contexts in the API Gateway and propagated to downstream services.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthenticatedUser {

    private Long userId;
    private String email;
    private String firstName;
    private String lastName;
    private List<String> roles;

    /**
     * Check if user has a specific role.
     */
    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }

    /**
     * Check if user has any of the specified roles.
     */
    public boolean hasAnyRole(String... rolesToCheck) {
        if (roles == null) return false;
        for (String role : rolesToCheck) {
            if (roles.contains(role)) return true;
        }
        return false;
    }

    /**
     * Convenience method to check if user is an admin.
     */
    public boolean isAdmin() {
        return hasRole("ADMIN");
    }

    /**
     * Convenience method to check if user is a seller.
     */
    public boolean isSeller() {
        return hasRole("SELLER");
    }

    /**
     * Convenience method to check if user is a customer.
     */
    public boolean isCustomer() {
        return hasRole("CUSTOMER");
    }
}
