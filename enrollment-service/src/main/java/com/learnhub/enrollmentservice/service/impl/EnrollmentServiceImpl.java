package com.learnhub.enrollmentservice.service.impl;

import com.learnhub.enrollmentservice.achievement.AchievementService;
import com.learnhub.enrollmentservice.client.CourseClient;
import com.learnhub.enrollmentservice.client.CourseDto;
import com.learnhub.enrollmentservice.client.UserClient;
import com.learnhub.enrollmentservice.client.UserDto;
import com.learnhub.enrollmentservice.dto.EnrollmentRequest;
import com.learnhub.enrollmentservice.dto.EnrollmentResponse;
import com.learnhub.enrollmentservice.entity.Enrollment;
import com.learnhub.enrollmentservice.entity.LessonProgress;
import com.learnhub.enrollmentservice.event.EnrollmentCreatedEvent;
import com.learnhub.enrollmentservice.event.EnrollmentEventPublisher;
import com.learnhub.enrollmentservice.exception.DuplicateResourceException;
import com.learnhub.enrollmentservice.exception.ResourceNotFoundException;
import com.learnhub.enrollmentservice.mapper.EnrollmentMapper;
import com.learnhub.enrollmentservice.repository.EnrollmentRepository;
import com.learnhub.enrollmentservice.repository.LessonProgressRepository;
import com.learnhub.enrollmentservice.service.EnrollmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollmentServiceImpl implements EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final EnrollmentMapper enrollmentMapper;
    private final EnrollmentEventPublisher eventPublisher;
    private final UserClient userClient;
    private final CourseClient courseClient;
    private final AchievementService achievementService;

    @Override
    @Transactional
    public EnrollmentResponse enroll(EnrollmentRequest request) {
        if (enrollmentRepository.existsByUserIdAndCourseId(request.userId(), request.courseId())) {
            throw new DuplicateResourceException(
                    "User " + request.userId() + " is already enrolled in course " + request.courseId());
        }

        UserDto user = userClient.getUserById(request.userId());
        if (user == null) {
            throw new ResourceNotFoundException("User not found with id: " + request.userId());
        }

        CourseDto course = courseClient.getCourseById(request.courseId());
        if (course == null) {
            throw new ResourceNotFoundException("Course not found with id: " + request.courseId());
        }

        Enrollment saved = enrollmentRepository.save(Enrollment.builder()
                .userId(request.userId())
                .courseId(request.courseId())
                .courseTitle(course.title())
                .build());
        log.info("Enrolled user={} into course={} (enrollmentId={})", user.id(), course.id(), saved.getId());

        eventPublisher.publishEnrollmentCreated(new EnrollmentCreatedEvent(
                saved.getId(), user.id(), course.id(), user.email(), course.title()));

        achievementService.evaluateAndAward(user.id());

        return enrollmentMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public EnrollmentResponse getById(Long id) {
        return enrollmentRepository.findById(id)
                .map(enrollmentMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getByUser(Long userId) {
        return enrollmentRepository.findByUserId(userId).stream()
                .map(enrollmentMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> getCompletedLessons(Long enrollmentId) {
        requireEnrollment(enrollmentId);
        return completedLessonIds(enrollmentId);
    }

    @Override
    @Transactional
    public List<Long> markLessonComplete(Long enrollmentId, Long lessonId) {
        Enrollment enrollment = requireEnrollment(enrollmentId);
        if (!lessonProgressRepository.existsByEnrollmentIdAndLessonId(enrollmentId, lessonId)) {
            lessonProgressRepository.save(LessonProgress.builder()
                    .enrollmentId(enrollmentId)
                    .lessonId(lessonId)
                    .build());
            log.info("Marked lesson={} complete for enrollment={}", lessonId, enrollmentId);
            achievementService.evaluateAndAward(enrollment.getUserId());
        }
        return completedLessonIds(enrollmentId);
    }

    @Override
    @Transactional
    public List<Long> markLessonIncomplete(Long enrollmentId, Long lessonId) {
        requireEnrollment(enrollmentId);
        lessonProgressRepository.deleteByEnrollmentIdAndLessonId(enrollmentId, lessonId);
        log.info("Marked lesson={} incomplete for enrollment={}", lessonId, enrollmentId);
        return completedLessonIds(enrollmentId);
    }

    private List<Long> completedLessonIds(Long enrollmentId) {
        return lessonProgressRepository.findByEnrollmentId(enrollmentId).stream()
                .map(LessonProgress::getLessonId)
                .toList();
    }

    private Enrollment requireEnrollment(Long enrollmentId) {
        return enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found with id: " + enrollmentId));
    }
}
