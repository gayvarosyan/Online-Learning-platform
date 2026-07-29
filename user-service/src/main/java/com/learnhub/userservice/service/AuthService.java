package com.learnhub.userservice.service;

import com.learnhub.userservice.dto.AuthResponse;
import com.learnhub.userservice.dto.ForgotPasswordRequest;
import com.learnhub.userservice.dto.LoginRequest;
import com.learnhub.userservice.dto.ResetPasswordRequest;
import com.learnhub.userservice.dto.UserResponse;

public interface AuthService {

    AuthResponse login(LoginRequest request);

    UserResponse currentUser(String authorizationHeader);

    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);
}
