package com.cloud.direct.upload.service;

import com.cloud.direct.upload.dto.LoginRequest;
import com.cloud.direct.upload.dto.RegisterRequest;
import com.cloud.direct.upload.dto.AuthResponse;
import com.cloud.direct.upload.entity.User;
import com.cloud.direct.upload.repository.UserRepository;
import com.cloud.direct.upload.config.security.JwtProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for user authentication and registration.
 * Handles password hashing, JWT generation, and user validation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final JwtProvider jwtProvider;
    private final AuditService auditService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * Register a new user with email and password.
     * Validates email uniqueness and hashes password.
     */
    public User register(RegisterRequest request) {
        log.info("Registering new user with email: {}", request.getEmail());

        if (userRepository.existsByEmail(request.getEmail())) {
            log.warn("Registration failed: email already exists - {}", request.getEmail());
            throw new IllegalArgumentException("Email already registered");
        }

        String passwordHash = passwordEncoder.encode(request.getPassword());

        User user = User.builder()
                .email(request.getEmail())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .passwordHash(passwordHash)
                .isActive(true)
                .build();

        User savedUser = userRepository.save(user);
        log.info("User registered successfully: {}", savedUser.getId());

        auditService.logAudit(savedUser, "USER_REGISTRATION", "SUCCESS",
                "User registered with email: " + request.getEmail());

        return savedUser;
    }

    /**
     * Authenticate user with email and password.
     * Returns JWT tokens on successful authentication.
     */
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for email: {}", request.getEmail());

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("Login failed: user not found - {}", request.getEmail());
                    return new IllegalArgumentException("Invalid email or password");
                });

        if (!user.getIsActive()) {
            log.warn("Login failed: user account inactive - {}", request.getEmail());
            throw new IllegalArgumentException("User account is inactive");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            log.warn("Login failed: invalid password - {}", request.getEmail());
            auditService.logAudit(user, "LOGIN_FAILED", "FAILURE", "Invalid password attempt");
            throw new IllegalArgumentException("Invalid email or password");
        }

        String accessToken = jwtProvider.generateAccessToken(user.getId(), user.getEmail());
        String refreshToken = jwtProvider.generateRefreshToken(user.getId(), user.getEmail());

        log.info("User logged in successfully: {}", user.getId());
        auditService.logAudit(user, "LOGIN_SUCCESS", "SUCCESS", "User logged in");

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .userId(user.getId())
                .email(user.getEmail())
                .expiresIn(jwtProvider.getAccessTokenExpirationMs())
                .build();
    }

    /**
     * Validate and refresh access token using refresh token.
     */
    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtProvider.isTokenValid(refreshToken)) {
            log.warn("Token refresh failed: invalid refresh token");
            throw new IllegalArgumentException("Invalid refresh token");
        }

        String userId = jwtProvider.getUserIdFromToken(refreshToken);
        String email = jwtProvider.getEmailFromToken(refreshToken);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        String newAccessToken = jwtProvider.generateAccessToken(userId, email);

        log.info("Access token refreshed for user: {}", userId);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .userId(userId)
                .email(email)
                .expiresIn(jwtProvider.getAccessTokenExpirationMs())
                .build();
    }
}

