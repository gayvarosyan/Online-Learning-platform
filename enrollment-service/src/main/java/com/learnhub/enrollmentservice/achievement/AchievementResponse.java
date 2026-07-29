package com.learnhub.enrollmentservice.achievement;

import java.time.Instant;

public record AchievementResponse(
        String type,
        String title,
        String description,
        boolean earned,
        Instant earnedAt
) {
}
