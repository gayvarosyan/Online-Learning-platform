package com.learnhub.userservice.service;

import com.learnhub.userservice.dto.AuthResponse;
import com.learnhub.userservice.dto.ForgotPasswordRequest;
import com.learnhub.userservice.dto.LoginRequest;
import com.learnhub.userservice.dto.ResetPasswordRequest;
import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.entity.Role;
import com.learnhub.userservice.entity.User;
import com.learnhub.userservice.event.PasswordResetRequestedEvent;
import com.learnhub.userservice.event.UserEventPublisher;
import com.learnhub.userservice.exception.InvalidCredentialsException;
import com.learnhub.userservice.repository.UserRepository;
import com.learnhub.userservice.security.JwtService;
import com.learnhub.userservice.service.impl.AuthServiceImpl;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserResponseFactory userResponseFactory;

    @Mock
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserEventPublisher eventPublisher;

    @InjectMocks
    private AuthServiceImpl authService;

    private User user;
    private UserResponse response;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .username("johndoe")
                .email("john@learnhub.com")
                .fullName("John Doe")
                .password("hashed")
                .role(Role.STUDENT)
                .createdAt(Instant.now())
                .build();
        response = new UserResponse(1L, "johndoe", "john@learnhub.com", "John Doe", Role.STUDENT, user.getCreatedAt(), null, null);
    }

    @Test
    void login_returnsTokenForValidCredentials() {
        when(userRepository.findByUsername("johndoe")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("jwt-token");
        when(jwtService.getExpirationMillis()).thenReturn(3600000L);
        when(userResponseFactory.create(user)).thenReturn(response);

        AuthResponse result = authService.login(new LoginRequest("johndoe", "secret123"));

        assertThat(result.token()).isEqualTo("jwt-token");
        assertThat(result.tokenType()).isEqualTo("Bearer");
        assertThat(result.user()).isEqualTo(response);
    }

    @Test
    void login_failsWhenPasswordDoesNotMatch() {
        when(userRepository.findByUsername("johndoe")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("johndoe", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void login_failsWhenUserUnknown() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("ghost", "secret123")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void currentUser_returnsUserForValidToken() {
        when(jwtService.extractUsername("jwt-token")).thenReturn("johndoe");
        when(userRepository.findByUsername("johndoe")).thenReturn(Optional.of(user));
        when(userResponseFactory.create(user)).thenReturn(response);

        assertThat(authService.currentUser("Bearer jwt-token")).isEqualTo(response);
    }

    @Test
    void currentUser_failsWhenHeaderMissing() {
        assertThatThrownBy(() -> authService.currentUser(null))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void currentUser_failsWhenTokenInvalid() {
        when(jwtService.extractUsername("bad")).thenThrow(new JwtException("bad token"));

        assertThatThrownBy(() -> authService.currentUser("Bearer bad"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void forgotPassword_issuesTokenAndPublishesEventWhenEmailKnown() {
        when(userRepository.findByEmail("john@learnhub.com")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        authService.forgotPassword(new ForgotPasswordRequest("john@learnhub.com"));

        assertThat(user.getResetToken()).isNotBlank();
        assertThat(user.getResetTokenExpiresAt()).isAfter(Instant.now());

        ArgumentCaptor<PasswordResetRequestedEvent> captor = ArgumentCaptor.forClass(PasswordResetRequestedEvent.class);
        verify(eventPublisher).publishPasswordResetRequested(captor.capture());
        assertThat(captor.getValue().userId()).isEqualTo(1L);
        assertThat(captor.getValue().resetToken()).isEqualTo(user.getResetToken());
    }

    @Test
    void forgotPassword_isSilentWhenEmailUnknown() {
        when(userRepository.findByEmail("ghost@learnhub.com")).thenReturn(Optional.empty());

        authService.forgotPassword(new ForgotPasswordRequest("ghost@learnhub.com"));

        verify(userRepository, never()).save(any());
        verify(eventPublisher, never()).publishPasswordResetRequested(any());
    }

    @Test
    void resetPassword_updatesPasswordAndClearsTokenWhenValid() {
        user.setResetToken("valid-token");
        user.setResetTokenExpiresAt(Instant.now().plusSeconds(60));
        when(userRepository.findByResetToken("valid-token")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newSecret123")).thenReturn("new-hashed");
        when(userRepository.save(user)).thenReturn(user);

        authService.resetPassword(new ResetPasswordRequest("valid-token", "newSecret123"));

        assertThat(user.getPassword()).isEqualTo("new-hashed");
        assertThat(user.getResetToken()).isNull();
        assertThat(user.getResetTokenExpiresAt()).isNull();
    }

    @Test
    void resetPassword_throwsWhenTokenUnknown() {
        when(userRepository.findByResetToken("bad-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.resetPassword(new ResetPasswordRequest("bad-token", "newSecret123")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void resetPassword_throwsWhenTokenExpired() {
        user.setResetToken("expired-token");
        user.setResetTokenExpiresAt(Instant.now().minusSeconds(60));
        when(userRepository.findByResetToken("expired-token")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.resetPassword(new ResetPasswordRequest("expired-token", "newSecret123")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(userRepository, never()).save(any());
    }
}
