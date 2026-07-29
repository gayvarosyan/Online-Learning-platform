package com.learnhub.enrollmentservice.client;

public record LessonDto(
        Long id,
        Long courseId,
        String title,
        String content
) {
}
