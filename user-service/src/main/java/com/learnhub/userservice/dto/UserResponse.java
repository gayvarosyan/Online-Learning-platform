package com.learnhub.userservice.dto;

import com.learnhub.userservice.entity.Role;

import java.time.Instant;

public record UserResponse(
        Long id,
        String username,
        String email,
        String fullName,
        Role role,
        Instant createdAt,
        String profilePictureUrl,
        String bio
) {
}
