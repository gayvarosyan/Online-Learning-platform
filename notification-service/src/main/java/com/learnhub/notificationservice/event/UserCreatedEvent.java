package com.learnhub.notificationservice.event;

public record UserCreatedEvent(
        Long userId,
        String username,
        String email,
        String fullName
) {
}
