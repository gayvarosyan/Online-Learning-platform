package com.learnhub.enrollmentservice.achievement;

public record AchievementContext(
        Long userId,
        String fullName,
        int enrollmentCount,
        int completedLessonCount,
        int completedCourseCount,
        int currentStreak
) {
}
