package com.commerceflow.auth.service;

import com.commerceflow.auth.dto.*;
import com.commerceflow.auth.entity.EmailVerificationToken;
import com.commerceflow.auth.entity.PasswordResetToken;
import com.commerceflow.auth.entity.RefreshToken;
import com.commerceflow.auth.entity.User;
import com.commerceflow.auth.exception.AuthException;
import com.commerceflow.auth.kafka.AuthEventPublisher;
import com.commerceflow.auth.repository.EmailVerificationTokenRepository;
import com.commerceflow.auth.repository.PasswordResetTokenRepository;
import com.commerceflow.auth.repository.RefreshTokenRepository;
import com.commerceflow.auth.repository.UserRepository;
import com.commerceflow.auth.util.JwtUtil;
import com.commerceflow.auth.util.TokenGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthEventPublisher eventPublisher;

    @Value("${app.jwt.refresh-token-expiration-ms:604800000}")
    private long refreshTokenExpirationMs;

    @Value("${app.jwt.remember-me-multiplier:4}")
    private int rememberMeMultiplier;

    @Value("${app.security.email-verification-expiry-hours:24}")
    private int emailVerificationExpiryHours;

    @Value("${app.security.password-reset-expiry-hours:1}")
    private int passwordResetExpiryHours;

    @Transactional
    public TokenResponse signup(SignupRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw AuthException.emailAlreadyExists(request.getEmail());
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw AuthException.usernameAlreadyExists(request.getUsername());
        }
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw AuthException.passwordMismatch();
        }

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .username(request.getUsername())
                .email(request.getEmail().toLowerCase().trim())
                .phone(request.getPhone())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(normalizeRole(request.getRole()))
                .isVerified(false)
                .isActive(true)
                .build();

        User savedUser = userRepository.save(user);
        log.info("User registered: id={}, email={}", savedUser.getId(), savedUser.getEmail());

        createEmailVerificationToken(savedUser);

        eventPublisher.publishUserCreated(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getFirstName(),
                savedUser.getLastName(),
                savedUser.getUsername(),
                savedUser.getPhone(),
                savedUser.getRole().name()
        );

        return generateTokenPair(savedUser, false);
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail().toLowerCase().trim())
                .orElseThrow(() -> AuthException.invalidCredentials());

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw AuthException.accountDisabled();
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw AuthException.invalidCredentials();
        }

        userRepository.updateLastLoginAt(user.getId(), LocalDateTime.now());

        boolean rememberMe = Boolean.TRUE.equals(request.getRememberMe());
        TokenResponse response = generateTokenPair(user, rememberMe);

        log.info("User logged in: id={}, email={}, rememberMe={}", user.getId(), user.getEmail(), rememberMe);
        return response;
    }

    @Transactional
    public TokenResponse refreshToken(RefreshTokenRequest request) {
        String tokenHash = TokenGenerator.hashToken(request.getRefreshToken());
        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> AuthException.invalidRefreshToken());

        if (!storedToken.isValid()) {
            throw AuthException.invalidRefreshToken();
        }

        User user = storedToken.getUser();
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw AuthException.accountDisabled();
        }

        refreshTokenRepository.revokeToken(tokenHash, LocalDateTime.now());

        return generateTokenPair(user, storedToken.getIsRememberMe());
    }

    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) return;

        String tokenHash = TokenGenerator.hashToken(refreshToken);
        refreshTokenRepository.revokeToken(tokenHash, LocalDateTime.now());
        log.info("User logged out");
    }

    @Transactional
    public void logoutAllDevices(Long userId) {
        refreshTokenRepository.revokeAllUserTokens(userId, LocalDateTime.now());
        log.info("All devices logged out for user: {}", userId);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail().toLowerCase().trim())
                .orElse(null);

        if (user == null) {
            log.debug("Password reset requested for non-existent email: {}", request.getEmail());
            return;
        }

        passwordResetTokenRepository.deleteExpiredTokens(LocalDateTime.now());

        String tokenValue = TokenGenerator.generateSecureToken();
        String tokenHash = TokenGenerator.hashToken(tokenValue);

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(LocalDateTime.now().plusHours(passwordResetExpiryHours))
                .build();
        passwordResetTokenRepository.save(resetToken);

        // TODO: Integrate with email service to send tokenValue to user
        log.info("Password reset token created for user: id={}", user.getId());
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw AuthException.passwordMismatch();
        }

        String tokenHash = TokenGenerator.hashToken(request.getToken());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> AuthException.invalidResetToken());

        if (!resetToken.isValid()) {
            throw AuthException.invalidResetToken();
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        userRepository.save(user);

        passwordResetTokenRepository.markAsUsed(tokenHash, LocalDateTime.now());
        refreshTokenRepository.revokeAllUserTokens(user.getId(), LocalDateTime.now());

        log.info("Password reset successful for user: id={}", user.getId());
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> AuthException.userNotFound(userId));
        return mapToProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> AuthException.userNotFound(userId));

        if (request.getEmail() != null && !request.getEmail().equalsIgnoreCase(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw AuthException.emailAlreadyExists(request.getEmail());
            }
            user.setEmail(request.getEmail().toLowerCase().trim());
            user.setIsVerified(false);
            createEmailVerificationToken(user);
        }

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());

        User updatedUser = userRepository.save(user);
        return mapToProfileResponse(updatedUser);
    }

    @Transactional
    public void verifyEmail(String token) {
        String tokenHash = TokenGenerator.hashToken(token);
        EmailVerificationToken verification = emailVerificationTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> AuthException.invalidVerificationToken());

        if (!verification.isValid()) {
            throw AuthException.invalidVerificationToken();
        }

        emailVerificationTokenRepository.markAsVerified(tokenHash, LocalDateTime.now());
        userRepository.markEmailVerified(verification.getUser().getId());

        log.info("Email verified for user: id={}", verification.getUser().getId());
    }

    private TokenResponse generateTokenPair(User user, boolean rememberMe) {
        long refreshDurationMs = rememberMe
                ? refreshTokenExpirationMs * rememberMeMultiplier
                : refreshTokenExpirationMs;

        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
        String refreshTokenValue = TokenGenerator.generateSecureToken();
        String refreshTokenHash = TokenGenerator.hashToken(refreshTokenValue);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(refreshTokenHash)
                .isRememberMe(rememberMe)
                .expiresAt(LocalDateTime.now().plus(refreshDurationMs, ChronoUnit.MILLIS))
                .build();
        refreshTokenRepository.save(refreshToken);

        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshTokenValue)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getAccessTokenExpirationMs() / 1000)
                .refreshExpiresIn(refreshDurationMs / 1000)
                .rememberMe(rememberMe)
                .user(mapToProfileResponse(user))
                .issuedAt(java.time.Instant.now())
                .build();
    }

    private void createEmailVerificationToken(User user) {
        emailVerificationTokenRepository.deleteExpiredTokens(LocalDateTime.now());

        String tokenValue = TokenGenerator.generateSecureToken();
        String tokenHash = TokenGenerator.hashToken(tokenValue);

        EmailVerificationToken token = EmailVerificationToken.builder()
                .user(user)
                .tokenHash(tokenHash)
                .email(user.getEmail())
                .expiresAt(LocalDateTime.now().plusHours(emailVerificationExpiryHours))
                .build();
        emailVerificationTokenRepository.save(token);

        // TODO: Send verification email with tokenValue
        log.info("Email verification token created for user: id={}", user.getId());
    }

    private User.Role normalizeRole(User.Role role) {
        return role != null ? role : User.Role.CUSTOMER;
    }

    private UserProfileResponse mapToProfileResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .username(user.getUsername())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().name())
                .isVerified(user.getIsVerified())
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }
}
