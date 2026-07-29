package com.learnhub.enrollmentservice.client;

public record CourseDto(
        Long id,
        String code,
        String title,
        boolean published
) {
}
