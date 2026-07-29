package com.learnhub.userservice.event;

public record PasswordResetRequestedEvent(
        Long userId,
        String email,
        String fullName,
        String resetToken
) {
}
