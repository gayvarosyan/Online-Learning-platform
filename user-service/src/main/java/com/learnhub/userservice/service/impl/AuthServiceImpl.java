package com.learnhub.userservice.service.impl;

import com.learnhub.userservice.dto.AuthResponse;
import com.learnhub.userservice.dto.ForgotPasswordRequest;
import com.learnhub.userservice.dto.LoginRequest;
import com.learnhub.userservice.dto.ResetPasswordRequest;
import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.entity.User;
import com.learnhub.userservice.event.PasswordResetRequestedEvent;
import com.learnhub.userservice.event.UserEventPublisher;
import com.learnhub.userservice.exception.InvalidCredentialsException;
import com.learnhub.userservice.repository.UserRepository;
import com.learnhub.userservice.security.JwtService;
import com.learnhub.userservice.service.AuthService;
import com.learnhub.userservice.service.UserResponseFactory;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(30);

    private final UserRepository userRepository;
    private final UserResponseFactory userResponseFactory;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid username or password"));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid username or password");
        }
        log.info("User {} authenticated", user.getUsername());
        return new AuthResponse(jwtService.generateToken(user), "Bearer",
                jwtService.getExpirationMillis(), userResponseFactory.create(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse currentUser(String authorizationHeader) {
        String username = resolveUsername(authorizationHeader);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid or expired token"));
        return userResponseFactory.create(user);
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {

        userRepository.findByEmail(request.email()).ifPresent(user -> {
            String token = UUID.randomUUID().toString();
            user.setResetToken(token);
            user.setResetTokenExpiresAt(Instant.now().plus(RESET_TOKEN_TTL));
            userRepository.save(user);
            log.info("Issued password reset token for userId={}", user.getId());

            eventPublisher.publishPasswordResetRequested(
                    new PasswordResetRequestedEvent(user.getId(), user.getEmail(), user.getFullName(), token));
        });
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByResetToken(request.token())
                .filter(candidate -> candidate.getResetTokenExpiresAt() != null
                        && candidate.getResetTokenExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new InvalidCredentialsException("Invalid or expired reset token"));

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setResetToken(null);
        user.setResetTokenExpiresAt(null);
        userRepository.save(user);
        log.info("Password reset completed for userId={}", user.getId());
    }

    private String resolveUsername(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            throw new InvalidCredentialsException("Missing bearer token");
        }
        try {
            return jwtService.extractUsername(authorizationHeader.substring(BEARER_PREFIX.length()));
        } catch (JwtException ex) {
            throw new InvalidCredentialsException("Invalid or expired token");
        }
    }
}
