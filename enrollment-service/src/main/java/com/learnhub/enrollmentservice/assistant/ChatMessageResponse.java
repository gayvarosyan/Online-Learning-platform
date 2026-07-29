package com.learnhub.enrollmentservice.assistant;

import java.time.Instant;

public record ChatMessageResponse(
        String role,
        String content,
        Instant createdAt
) {
}
