package com.learnhub.enrollmentservice.client;

public record UserDto(
        Long id,
        String username,
        String email,
        String fullName
) {
}
