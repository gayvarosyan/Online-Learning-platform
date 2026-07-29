package com.learnhub.enrollmentservice.dto;

import java.time.Instant;

public record EnrollmentResponse(
        Long id,
        Long userId,
        Long courseId,
        String courseTitle,
        Instant enrolledAt
) {
}
