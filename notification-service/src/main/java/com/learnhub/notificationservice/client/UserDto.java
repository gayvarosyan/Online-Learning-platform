package com.learnhub.notificationservice.client;

public record UserDto(
        Long id,
        String username,
        String email,
        String fullName,
        String role
) {
}
