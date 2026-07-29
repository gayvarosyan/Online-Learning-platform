package com.learnhub.courseservice.dto;

public record LessonResponse(
        Long id,
        Long courseId,
        String title,
        String content,
        int orderIndex,
        int durationMinutes
) {
}
