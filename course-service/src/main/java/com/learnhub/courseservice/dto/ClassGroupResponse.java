package com.learnhub.courseservice.dto;

import java.time.Instant;

public record ClassGroupResponse(
        Long id,
        Long courseId,
        String courseTitle,
        Long instructorId,
        String name,
        String description,
        long memberCount,
        Instant createdAt
) {
}
