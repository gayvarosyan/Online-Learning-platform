package com.learnhub.enrollmentservice.streak;

import com.learnhub.enrollmentservice.entity.Enrollment;
import com.learnhub.enrollmentservice.repository.EnrollmentRepository;
import com.learnhub.enrollmentservice.repository.LessonProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.NavigableSet;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StreakServiceImpl implements StreakService {

    private static final ZoneOffset ZONE = ZoneOffset.UTC;
    private static final StreakResponse NO_ACTIVITY = new StreakResponse(0, 0, 0, null);

    private final EnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository lessonProgressRepository;

    @Override
    @Transactional(readOnly = true)
    public StreakResponse getStreak(Long userId) {
        var enrollmentIds = enrollmentRepository.findByUserId(userId).stream()
                .map(Enrollment::getId)
                .toList();
        if (enrollmentIds.isEmpty()) {
            return NO_ACTIVITY;
        }

        NavigableSet<LocalDate> activeDays = lessonProgressRepository.findByEnrollmentIdIn(enrollmentIds).stream()
                .map(progress -> LocalDate.ofInstant(progress.getCompletedAt(), ZONE))
                .collect(Collectors.toCollection(TreeSet::new));
        if (activeDays.isEmpty()) {
            return NO_ACTIVITY;
        }

        return new StreakResponse(
                currentStreak(activeDays), longestStreak(activeDays), activeDays.size(), activeDays.last());
    }

    private int currentStreak(NavigableSet<LocalDate> activeDays) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate mostRecent = activeDays.last();
        if (mostRecent.isBefore(today.minusDays(1))) {
            return 0;
        }

        int streak = 0;
        LocalDate cursor = mostRecent;
        while (activeDays.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private int longestStreak(NavigableSet<LocalDate> activeDays) {
        int longest = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : activeDays) {
            run = (previous != null && day.equals(previous.plusDays(1))) ? run + 1 : 1;
            longest = Math.max(longest, run);
            previous = day;
        }
        return longest;
    }
}
