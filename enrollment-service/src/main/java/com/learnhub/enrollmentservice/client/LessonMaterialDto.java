package com.learnhub.enrollmentservice.client;

public record LessonMaterialDto(
        Long id,
        Long lessonId,
        String fileName,
        String contentType,
        Long sizeBytes,
        String downloadUrl
) {
}
