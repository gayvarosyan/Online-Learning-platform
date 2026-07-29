package com.learnhub.enrollmentservice.event;

public record EnrollmentCreatedEvent(
        Long enrollmentId,
        Long userId,
        Long courseId,
        String userEmail,
        String courseTitle
) {
}
