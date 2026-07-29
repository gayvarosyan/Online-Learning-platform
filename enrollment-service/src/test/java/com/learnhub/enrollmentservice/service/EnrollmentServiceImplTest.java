package com.learnhub.enrollmentservice.service;

import com.learnhub.enrollmentservice.achievement.AchievementService;
import com.learnhub.enrollmentservice.client.CourseClient;
import com.learnhub.enrollmentservice.client.CourseDto;
import com.learnhub.enrollmentservice.client.UserClient;
import com.learnhub.enrollmentservice.client.UserDto;
import com.learnhub.enrollmentservice.dto.EnrollmentRequest;
import com.learnhub.enrollmentservice.dto.EnrollmentResponse;
import com.learnhub.enrollmentservice.entity.Enrollment;
import com.learnhub.enrollmentservice.event.EnrollmentCreatedEvent;
import com.learnhub.enrollmentservice.event.EnrollmentEventPublisher;
import com.learnhub.enrollmentservice.exception.DuplicateResourceException;
import com.learnhub.enrollmentservice.exception.ResourceNotFoundException;
import com.learnhub.enrollmentservice.mapper.EnrollmentMapper;
import com.learnhub.enrollmentservice.repository.EnrollmentRepository;
import com.learnhub.enrollmentservice.service.impl.EnrollmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceImplTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private com.learnhub.enrollmentservice.repository.LessonProgressRepository lessonProgressRepository;

    @Mock
    private EnrollmentMapper enrollmentMapper;

    @Mock
    private EnrollmentEventPublisher eventPublisher;

    @Mock
    private UserClient userClient;

    @Mock
    private CourseClient courseClient;

    @Mock
    private AchievementService achievementService;

    @InjectMocks
    private EnrollmentServiceImpl enrollmentService;

    private EnrollmentRequest request;

    @BeforeEach
    void setUp() {
        request = new EnrollmentRequest(1L, 2L);
    }

    @Test
    void enroll_validatesBothServicesPersistsAndPublishes() {
        when(enrollmentRepository.existsByUserIdAndCourseId(1L, 2L)).thenReturn(false);
        when(userClient.getUserById(1L)).thenReturn(new UserDto(1L, "johndoe", "john@learnhub.com", "John Doe"));
        when(courseClient.getCourseById(2L)).thenReturn(new CourseDto(2L, "JAVA-101", "Java Basics", true));
        Enrollment saved = Enrollment.builder().id(5L).userId(1L).courseId(2L).courseTitle("Java Basics").enrolledAt(Instant.now()).build();
        when(enrollmentRepository.save(any(Enrollment.class))).thenReturn(saved);
        when(enrollmentMapper.toResponse(saved)).thenReturn(
                new EnrollmentResponse(5L, 1L, 2L, "Java Basics", saved.getEnrolledAt()));

        EnrollmentResponse result = enrollmentService.enroll(request);

        assertThat(result.id()).isEqualTo(5L);
        assertThat(result.courseTitle()).isEqualTo("Java Basics");

        ArgumentCaptor<EnrollmentCreatedEvent> event = ArgumentCaptor.forClass(EnrollmentCreatedEvent.class);
        verify(eventPublisher).publishEnrollmentCreated(event.capture());
        assertThat(event.getValue().userEmail()).isEqualTo("john@learnhub.com");
        assertThat(event.getValue().courseTitle()).isEqualTo("Java Basics");
        verify(achievementService).evaluateAndAward(1L);
    }

    @Test
    void enroll_failsWhenAlreadyEnrolled() {
        when(enrollmentRepository.existsByUserIdAndCourseId(1L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> enrollmentService.enroll(request))
                .isInstanceOf(DuplicateResourceException.class);

        verify(userClient, never()).getUserById(any());
    }

    @Test
    void enroll_failsWhenUserMissing() {
        when(enrollmentRepository.existsByUserIdAndCourseId(1L, 2L)).thenReturn(false);
        when(userClient.getUserById(1L)).thenReturn(null);

        assertThatThrownBy(() -> enrollmentService.enroll(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found");

        verify(courseClient, never()).getCourseById(any());
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void enroll_failsWhenCourseMissing() {
        when(enrollmentRepository.existsByUserIdAndCourseId(1L, 2L)).thenReturn(false);
        when(userClient.getUserById(1L)).thenReturn(new UserDto(1L, "johndoe", "john@learnhub.com", "John Doe"));
        when(courseClient.getCourseById(2L)).thenReturn(null);

        assertThatThrownBy(() -> enrollmentService.enroll(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Course not found");

        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void markLessonComplete_savesWhenNotAlreadyComplete() {
        Enrollment enrollment = Enrollment.builder().id(5L).userId(1L).courseId(2L).courseTitle("Java Basics").build();
        when(enrollmentRepository.findById(5L)).thenReturn(Optional.of(enrollment));
        when(lessonProgressRepository.existsByEnrollmentIdAndLessonId(5L, 10L)).thenReturn(false);
        when(lessonProgressRepository.findByEnrollmentId(5L)).thenReturn(List.of(
                com.learnhub.enrollmentservice.entity.LessonProgress.builder().enrollmentId(5L).lessonId(10L).build()));

        assertThat(enrollmentService.markLessonComplete(5L, 10L)).containsExactly(10L);
        verify(lessonProgressRepository).save(any());
        verify(achievementService).evaluateAndAward(1L);
    }

    @Test
    void markLessonComplete_isIdempotent() {
        Enrollment enrollment = Enrollment.builder().id(5L).userId(1L).courseId(2L).courseTitle("Java Basics").build();
        when(enrollmentRepository.findById(5L)).thenReturn(Optional.of(enrollment));
        when(lessonProgressRepository.existsByEnrollmentIdAndLessonId(5L, 10L)).thenReturn(true);
        when(lessonProgressRepository.findByEnrollmentId(5L)).thenReturn(List.of(
                com.learnhub.enrollmentservice.entity.LessonProgress.builder().enrollmentId(5L).lessonId(10L).build()));

        enrollmentService.markLessonComplete(5L, 10L);
        verify(lessonProgressRepository, never()).save(any());
        verify(achievementService, never()).evaluateAndAward(any());
    }

    @Test
    void markLessonComplete_throwsWhenEnrollmentMissing() {
        when(enrollmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.markLessonComplete(99L, 10L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
