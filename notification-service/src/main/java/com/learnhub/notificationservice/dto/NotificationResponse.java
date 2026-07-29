package com.learnhub.notificationservice.dto;

import com.learnhub.notificationservice.entity.NotificationType;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        Long userId,
        String recipient,
        NotificationType type,
        String message,
        Instant createdAt
) {
}
