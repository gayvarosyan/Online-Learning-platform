package com.learnhub.enrollmentservice.streak;

import com.learnhub.enrollmentservice.entity.Enrollment;
import com.learnhub.enrollmentservice.entity.LessonProgress;
import com.learnhub.enrollmentservice.repository.EnrollmentRepository;
import com.learnhub.enrollmentservice.repository.LessonProgressRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StreakServiceImplTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private LessonProgressRepository lessonProgressRepository;

    @InjectMocks
    private StreakServiceImpl streakService;

    private static Instant onDay(LocalDate day) {
        return day.atStartOfDay(ZoneOffset.UTC).toInstant().plusSeconds(3600);
    }

    private static LessonProgress progressOn(LocalDate day) {
        return LessonProgress.builder().enrollmentId(1L).lessonId(1L).completedAt(onDay(day)).build();
    }

    @Test
    void getStreak_returnsZeroesWhenUserHasNoEnrollments() {
        when(enrollmentRepository.findByUserId(1L)).thenReturn(List.of());

        StreakResponse result = streakService.getStreak(1L);

        assertThat(result).isEqualTo(new StreakResponse(0, 0, 0, null));
    }

    @Test
    void getStreak_returnsZeroesWhenNoLessonsCompleted() {
        when(enrollmentRepository.findByUserId(1L)).thenReturn(List.of(Enrollment.builder().id(1L).build()));
        when(lessonProgressRepository.findByEnrollmentIdIn(anyCollection())).thenReturn(List.of());

        StreakResponse result = streakService.getStreak(1L);

        assertThat(result).isEqualTo(new StreakResponse(0, 0, 0, null));
    }

    @Test
    void getStreak_countsConsecutiveDaysEndingToday() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        when(enrollmentRepository.findByUserId(1L)).thenReturn(List.of(Enrollment.builder().id(1L).build()));
        when(lessonProgressRepository.findByEnrollmentIdIn(anyCollection())).thenReturn(List.of(
                progressOn(today.minusDays(2)), progressOn(today.minusDays(1)), progressOn(today)));

        StreakResponse result = streakService.getStreak(1L);

        assertThat(result.currentStreak()).isEqualTo(3);
        assertThat(result.longestStreak()).isEqualTo(3);
        assertThat(result.totalActiveDays()).isEqualTo(3);
        assertThat(result.lastActiveDate()).isEqualTo(today);
    }

    @Test
    void getStreak_stillCountsCurrentWhenLastActivityWasYesterday() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        when(enrollmentRepository.findByUserId(1L)).thenReturn(List.of(Enrollment.builder().id(1L).build()));
        when(lessonProgressRepository.findByEnrollmentIdIn(anyCollection())).thenReturn(List.of(
                progressOn(today.minusDays(2)), progressOn(today.minusDays(1))));

        StreakResponse result = streakService.getStreak(1L);

        assertThat(result.currentStreak()).isEqualTo(2);
    }

    @Test
    void getStreak_resetsCurrentToZeroWhenLastActivityOlderThanYesterday() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        when(enrollmentRepository.findByUserId(1L)).thenReturn(List.of(Enrollment.builder().id(1L).build()));
        when(lessonProgressRepository.findByEnrollmentIdIn(anyCollection())).thenReturn(List.of(
                progressOn(today.minusDays(5))));

        StreakResponse result = streakService.getStreak(1L);

        assertThat(result.currentStreak()).isEqualTo(0);
        assertThat(result.longestStreak()).isEqualTo(1);
        assertThat(result.lastActiveDate()).isEqualTo(today.minusDays(5));
    }

    @Test
    void getStreak_longestStreakSurvivesAGapAfterCurrentBreaks() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        when(enrollmentRepository.findByUserId(1L)).thenReturn(List.of(Enrollment.builder().id(1L).build()));
        when(lessonProgressRepository.findByEnrollmentIdIn(anyCollection())).thenReturn(List.of(
                progressOn(today.minusDays(10)), progressOn(today.minusDays(9)), progressOn(today.minusDays(8)),
                progressOn(today.minusDays(7)), progressOn(today.minusDays(1))));

        StreakResponse result = streakService.getStreak(1L);

        assertThat(result.longestStreak()).isEqualTo(4);
        assertThat(result.currentStreak()).isEqualTo(1);
        assertThat(result.totalActiveDays()).isEqualTo(5);
    }

    @Test
    void getStreak_deduplicatesMultipleCompletionsOnSameDay() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        when(enrollmentRepository.findByUserId(1L)).thenReturn(List.of(Enrollment.builder().id(1L).build()));
        when(lessonProgressRepository.findByEnrollmentIdIn(anyCollection())).thenReturn(List.of(
                progressOn(today), LessonProgress.builder().enrollmentId(1L).lessonId(2L).completedAt(onDay(today).plusSeconds(60)).build()));

        StreakResponse result = streakService.getStreak(1L);

        assertThat(result.currentStreak()).isEqualTo(1);
        assertThat(result.totalActiveDays()).isEqualTo(1);
    }
}
