package com.learnhub.enrollmentservice.streak;

import java.time.LocalDate;

public record StreakResponse(
        int currentStreak,
        int longestStreak,
        int totalActiveDays,
        LocalDate lastActiveDate
) {
}
