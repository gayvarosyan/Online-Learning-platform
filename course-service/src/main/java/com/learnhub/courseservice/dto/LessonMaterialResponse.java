package com.learnhub.courseservice.dto;

import java.time.Instant;

public record LessonMaterialResponse(
        Long id,
        Long lessonId,
        String fileName,
        String contentType,
        Long sizeBytes,
        String downloadUrl,
        Instant uploadedAt
) {
}
