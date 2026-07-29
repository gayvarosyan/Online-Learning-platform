package com.learnhub.enrollmentservice.service;

import com.learnhub.enrollmentservice.dto.EnrollmentRequest;
import com.learnhub.enrollmentservice.dto.EnrollmentResponse;

import java.util.List;

public interface EnrollmentService {

    EnrollmentResponse enroll(EnrollmentRequest request);

    EnrollmentResponse getById(Long id);

    List<EnrollmentResponse> getByUser(Long userId);

    List<Long> getCompletedLessons(Long enrollmentId);

    List<Long> markLessonComplete(Long enrollmentId, Long lessonId);

    List<Long> markLessonIncomplete(Long enrollmentId, Long lessonId);
}
