package com.learnhub.userservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.userservice.dto.AuthResponse;
import com.learnhub.userservice.dto.ForgotPasswordRequest;
import com.learnhub.userservice.dto.LoginRequest;
import com.learnhub.userservice.dto.ResetPasswordRequest;
import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.entity.Role;
import com.learnhub.userservice.exception.InvalidCredentialsException;
import com.learnhub.userservice.security.SecurityConfig;
import com.learnhub.userservice.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @Test
    void login_returns200WithToken() throws Exception {
        UserResponse user = new UserResponse(1L, "johndoe", "john@learnhub.com", "John Doe", Role.STUDENT, Instant.now(), null, null);
        when(authService.login(any())).thenReturn(new AuthResponse("jwt-token", "Bearer", 3600000L, user));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("johndoe", "secret123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.user.username").value("johndoe"));
    }

    @Test
    void login_returns400OnInvalidPayload() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("", ""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_returns401OnBadCredentials() throws Exception {
        when(authService.login(any())).thenThrow(new InvalidCredentialsException("Invalid username or password"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("johndoe", "wrong"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void me_returns200ForValidToken() throws Exception {
        UserResponse user = new UserResponse(1L, "johndoe", "john@learnhub.com", "John Doe", Role.STUDENT, Instant.now(), null, null);
        when(authService.currentUser(anyString())).thenReturn(user);

        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer jwt-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("johndoe"));
    }

    @Test
    void forgotPassword_returns204() throws Exception {
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequest("john@learnhub.com"))))
                .andExpect(status().isNoContent());

        verify(authService).forgotPassword(any());
    }

    @Test
    void forgotPassword_returns400OnInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequest("not-an-email"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resetPassword_returns204() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest("token-123", "newSecret123"))))
                .andExpect(status().isNoContent());

        verify(authService).resetPassword(any());
    }

    @Test
    void resetPassword_returns401OnInvalidToken() throws Exception {
        doThrow(new InvalidCredentialsException("Invalid or expired reset token")).when(authService).resetPassword(any());

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest("bad-token", "newSecret123"))))
                .andExpect(status().isUnauthorized());
    }
}
