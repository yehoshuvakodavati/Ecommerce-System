package com.commerceflow.auth.exception;

import lombok.Getter;

/**
 * Domain-specific exception for authentication failures.
 * Maps to appropriate HTTP status codes via global exception handler.
 */
@Getter
public class AuthException extends RuntimeException {

    private final String errorCode;
    private final int statusCode;

    public AuthException(String errorCode, String message, int statusCode) {
        super(message);
        this.errorCode = errorCode;
        this.statusCode = statusCode;
    }

    public static AuthException emailAlreadyExists(String email) {
        return new AuthException("EMAIL_ALREADY_EXISTS",
                "An account already exists with email: " + email, 409);
    }

    public static AuthException usernameAlreadyExists(String username) {
        return new AuthException("USERNAME_ALREADY_EXISTS",
                "Username is already taken: " + username, 409);
    }

    public static AuthException invalidCredentials() {
        return new AuthException("INVALID_CREDENTIALS",
                "Invalid email or password", 401);
    }

    public static AuthException accountDisabled() {
        return new AuthException("ACCOUNT_DISABLED",
                "Account is disabled. Please contact support.", 403);
    }

    public static AuthException passwordMismatch() {
        return new AuthException("PASSWORD_MISMATCH",
                "Passwords do not match", 400);
    }

    public static AuthException invalidRefreshToken() {
        return new AuthException("INVALID_REFRESH_TOKEN",
                "Invalid or expired refresh token", 401);
    }

    public static AuthException invalidResetToken() {
        return new AuthException("INVALID_RESET_TOKEN",
                "Invalid or expired password reset token", 400);
    }

    public static AuthException invalidVerificationToken() {
        return new AuthException("INVALID_VERIFICATION_TOKEN",
                "Invalid or expired email verification token", 400);
    }

    public static AuthException userNotFound(Long userId) {
        return new AuthException("USER_NOT_FOUND",
                "User not found with id: " + userId, 404);
    }

    public static AuthException unauthorized() {
        return new AuthException("UNAUTHORIZED",
                "You are not authorized to perform this action", 401);
    }
}
