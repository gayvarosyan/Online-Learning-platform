package com.learnhub.notificationservice.event;

public record PasswordResetRequestedEvent(
        Long userId,
        String email,
        String fullName,
        String resetToken
) {
}
