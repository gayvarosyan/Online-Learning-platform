package com.learnhub.userservice.event;

public record UserCreatedEvent(
        Long userId,
        String username,
        String email,
        String fullName
) {
}
