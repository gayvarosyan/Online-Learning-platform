package com.learnhub.notificationservice.client;

public record CourseDto(
        Long id,
        String code,
        String title,
        boolean published
) {
}
