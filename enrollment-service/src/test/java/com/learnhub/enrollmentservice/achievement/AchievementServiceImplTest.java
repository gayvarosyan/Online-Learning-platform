package com.learnhub.enrollmentservice.achievement;

import com.learnhub.enrollmentservice.ai.AiTextGenerationService;
import com.learnhub.enrollmentservice.client.CourseClient;
import com.learnhub.enrollmentservice.client.LessonDto;
import com.learnhub.enrollmentservice.client.UserLookupHelper;
import com.learnhub.enrollmentservice.entity.Enrollment;
import com.learnhub.enrollmentservice.entity.LessonProgress;
import com.learnhub.enrollmentservice.repository.EnrollmentRepository;
import com.learnhub.enrollmentservice.repository.LessonProgressRepository;
import com.learnhub.enrollmentservice.streak.StreakResponse;
import com.learnhub.enrollmentservice.streak.StreakService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AchievementServiceImplTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private LessonProgressRepository lessonProgressRepository;

    @Mock
    private AchievementRepository achievementRepository;

    @Mock
    private UserLookupHelper userLookupHelper;

    @Mock
    private CourseClient courseClient;

    @Mock
    private AiTextGenerationService aiTextGenerationService;

    @Mock
    private StreakService streakService;

    private AchievementServiceImpl achievementService;

    @BeforeEach
    void setUp() {
        lenient().when(streakService.getStreak(anyLong())).thenReturn(new StreakResponse(0, 0, 0, null));
        List<AchievementRule> rules = new AchievementRuleConfig().achievementRules();
        achievementService = new AchievementServiceImpl(
                enrollmentRepository, lessonProgressRepository, achievementRepository,
                userLookupHelper, courseClient, aiTextGenerationService, streakService, rules);
    }

    @Test
    void evaluateAndAward_awardsWelcomeAboardOnFirstEnrollment() {
        Enrollment enrollment = Enrollment.builder().id(1L).userId(9L).courseId(2L).build();
        when(enrollmentRepository.findByUserId(9L)).thenReturn(List.of(enrollment));
        when(lessonProgressRepository.findByEnrollmentId(1L)).thenReturn(List.of());
        when(courseClient.getLessons(2L)).thenReturn(List.of(new LessonDto(1L, 2L, "Lesson 1", "Content 1"), new LessonDto(2L, 2L, "Lesson 2", "Content 2")));
        when(userLookupHelper.resolveFullName(9L, "Learner")).thenReturn("Jane Doe");
        when(achievementRepository.findByUserId(9L)).thenReturn(List.of());
        when(aiTextGenerationService.generate(any())).thenReturn(Optional.of("Great job Jane!"));
        when(achievementRepository.save(any())).thenAnswer(inv -> {
            Achievement a = inv.getArgument(0);
            a.setId(100L);
            a.setEarnedAt(java.time.Instant.now());
            return a;
        });

        List<AchievementResponse> newlyEarned = achievementService.evaluateAndAward(9L);

        assertThat(newlyEarned).hasSize(1);
        assertThat(newlyEarned.get(0).type()).isEqualTo("WELCOME_ABOARD");
        assertThat(newlyEarned.get(0).description()).isEqualTo("Great job Jane!");
        assertThat(newlyEarned.get(0).earned()).isTrue();
    }

    @Test
    void evaluateAndAward_truncatesOverlongAiDescriptionBeforePersisting() {
        Enrollment enrollment = Enrollment.builder().id(1L).userId(9L).courseId(2L).build();
        when(enrollmentRepository.findByUserId(9L)).thenReturn(List.of(enrollment));
        when(lessonProgressRepository.findByEnrollmentId(1L)).thenReturn(List.of());
        when(courseClient.getLessons(2L)).thenReturn(List.of());
        when(userLookupHelper.resolveFullName(9L, "Learner")).thenReturn("Jane Doe");
        when(achievementRepository.findByUserId(9L)).thenReturn(List.of());
        when(aiTextGenerationService.generate(any())).thenReturn(Optional.of("x".repeat(600)));
        when(achievementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<AchievementResponse> newlyEarned = achievementService.evaluateAndAward(9L);

        assertThat(newlyEarned.get(0).description()).hasSize(500);
    }

    @Test
    void evaluateAndAward_skipsAlreadyEarnedAchievements() {
        Enrollment enrollment = Enrollment.builder().id(1L).userId(9L).courseId(2L).build();
        when(enrollmentRepository.findByUserId(9L)).thenReturn(List.of(enrollment));
        when(lessonProgressRepository.findByEnrollmentId(1L)).thenReturn(List.of());
        when(courseClient.getLessons(2L)).thenReturn(List.of());
        when(userLookupHelper.resolveFullName(9L, "Learner")).thenReturn("Jane Doe");
        when(achievementRepository.findByUserId(9L)).thenReturn(List.of(
                Achievement.builder().id(1L).userId(9L).type(AchievementType.WELCOME_ABOARD).description("x").build()));

        List<AchievementResponse> newlyEarned = achievementService.evaluateAndAward(9L);

        assertThat(newlyEarned).isEmpty();
    }

    @Test
    void evaluateAndAward_usesFallbackDescriptionWhenAiUnavailable() {
        Enrollment enrollment = Enrollment.builder().id(1L).userId(9L).courseId(2L).build();
        when(enrollmentRepository.findByUserId(9L)).thenReturn(List.of(enrollment));
        when(lessonProgressRepository.findByEnrollmentId(1L)).thenReturn(List.of());
        when(courseClient.getLessons(2L)).thenReturn(List.of());
        when(userLookupHelper.resolveFullName(9L, "Learner")).thenReturn("Jane Doe");
        when(achievementRepository.findByUserId(9L)).thenReturn(List.of());
        when(aiTextGenerationService.generate(any())).thenReturn(Optional.empty());
        when(achievementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<AchievementResponse> newlyEarned = achievementService.evaluateAndAward(9L);

        assertThat(newlyEarned.get(0).description()).isEqualTo(AchievementType.WELCOME_ABOARD.getDefaultDescription());
    }

    @Test
    void evaluateAndAward_returnsEmptyListWhenDownstreamFails() {
        when(enrollmentRepository.findByUserId(9L)).thenThrow(new RuntimeException("db down"));

        List<AchievementResponse> newlyEarned = achievementService.evaluateAndAward(9L);

        assertThat(newlyEarned).isEmpty();
    }

    @Test
    void evaluateAndAward_awardsCourseFinisherWhenAllLessonsComplete() {
        Enrollment enrollment = Enrollment.builder().id(1L).userId(9L).courseId(2L).build();
        when(enrollmentRepository.findByUserId(9L)).thenReturn(List.of(enrollment));
        when(lessonProgressRepository.findByEnrollmentId(1L)).thenReturn(List.of(
                LessonProgress.builder().enrollmentId(1L).lessonId(1L).build(),
                LessonProgress.builder().enrollmentId(1L).lessonId(2L).build()));
        when(courseClient.getLessons(2L)).thenReturn(List.of(new LessonDto(1L, 2L, "Lesson 1", "Content 1"), new LessonDto(2L, 2L, "Lesson 2", "Content 2")));
        when(userLookupHelper.resolveFullName(9L, "Learner")).thenReturn("Jane Doe");
        when(achievementRepository.findByUserId(9L)).thenReturn(List.of());
        when(aiTextGenerationService.generate(any())).thenReturn(Optional.empty());
        when(achievementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<AchievementResponse> newlyEarned = achievementService.evaluateAndAward(9L);

        assertThat(newlyEarned).extracting(AchievementResponse::type)
                .contains("WELCOME_ABOARD", "FIRST_STEPS", "COURSE_FINISHER");
    }

    @Test
    void evaluateAndAward_awardsStreakStarterWhenCurrentStreakReachesThreshold() {
        Enrollment enrollment = Enrollment.builder().id(1L).userId(9L).courseId(2L).build();
        when(enrollmentRepository.findByUserId(9L)).thenReturn(List.of(enrollment));
        when(lessonProgressRepository.findByEnrollmentId(1L)).thenReturn(List.of());
        when(courseClient.getLessons(2L)).thenReturn(List.of());
        when(userLookupHelper.resolveFullName(9L, "Learner")).thenReturn("Jane Doe");
        when(achievementRepository.findByUserId(9L)).thenReturn(List.of(
                Achievement.builder().id(1L).userId(9L).type(AchievementType.WELCOME_ABOARD).description("x").build()));
        when(streakService.getStreak(9L)).thenReturn(new StreakResponse(3, 3, 3, null));
        when(aiTextGenerationService.generate(any())).thenReturn(Optional.empty());
        when(achievementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<AchievementResponse> newlyEarned = achievementService.evaluateAndAward(9L);

        assertThat(newlyEarned).extracting(AchievementResponse::type).containsExactly("STREAK_STARTER");
    }

    @Test
    void getCatalogForUser_returnsAllTypesWithEarnedFlag() {
        when(achievementRepository.findByUserId(9L)).thenReturn(List.of(
                Achievement.builder().id(1L).userId(9L).type(AchievementType.WELCOME_ABOARD)
                        .description("Nice!").earnedAt(java.time.Instant.now()).build()));

        List<AchievementResponse> catalog = achievementService.getCatalogForUser(9L);

        assertThat(catalog).hasSize(10);
        assertThat(catalog).filteredOn(r -> r.type().equals("WELCOME_ABOARD"))
                .allSatisfy(r -> {
                    assertThat(r.earned()).isTrue();
                    assertThat(r.description()).isEqualTo("Nice!");
                });
        assertThat(catalog).filteredOn(r -> !r.type().equals("WELCOME_ABOARD"))
                .allSatisfy(r -> assertThat(r.earned()).isFalse());
    }
}
