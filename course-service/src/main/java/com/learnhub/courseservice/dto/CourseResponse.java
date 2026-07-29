package com.learnhub.courseservice.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record CourseResponse(
        Long id,
        String code,
        String title,
        String description,
        String instructorName,
        String category,
        BigDecimal price,
        boolean published,
        Instant createdAt
) {
}
