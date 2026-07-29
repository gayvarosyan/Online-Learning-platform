package com.learnhub.chatservice.dto;

public record PresenceResponse(
        Long userId,
        String status,
        String lastSeenAt
) {
}
