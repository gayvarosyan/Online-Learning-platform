package com.learnhub.enrollmentservice.achievement;

import com.learnhub.enrollmentservice.ai.AiTextGenerationService;
import com.learnhub.enrollmentservice.client.CourseClient;
import com.learnhub.enrollmentservice.client.UserLookupHelper;
import com.learnhub.enrollmentservice.entity.Enrollment;
import com.learnhub.enrollmentservice.repository.EnrollmentRepository;
import com.learnhub.enrollmentservice.repository.LessonProgressRepository;
import com.learnhub.enrollmentservice.streak.StreakService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AchievementServiceImpl implements AchievementService {

    private static final int MAX_DESCRIPTION_CHARS = 500;

    private final EnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final AchievementRepository achievementRepository;
    private final UserLookupHelper userLookupHelper;
    private final CourseClient courseClient;
    private final AiTextGenerationService aiTextGenerationService;
    private final StreakService streakService;
    private final List<AchievementRule> rules;

    @Override
    @Transactional(readOnly = true)
    public List<AchievementResponse> getCatalogForUser(Long userId) {
        Map<AchievementType, Achievement> earned = achievementRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(Achievement::getType, a -> a));

        return rules.stream()
                .map(AchievementRule::type)
                .distinct()
                .map(type -> toResponse(type, earned.get(type)))
                .toList();
    }

    @Override
    @Transactional
    public List<AchievementResponse> evaluateAndAward(Long userId) {
        try {
            AchievementContext context = buildContext(userId);
            Set<AchievementType> alreadyEarned = achievementRepository.findByUserId(userId).stream()
                    .map(Achievement::getType)
                    .collect(Collectors.toSet());

            List<AchievementResponse> newlyEarned = new ArrayList<>();
            for (AchievementRule rule : rules) {
                AchievementType type = rule.type();
                if (alreadyEarned.contains(type) || !rule.isSatisfied(context)) {
                    continue;
                }
                Achievement saved = achievementRepository.save(Achievement.builder()
                        .userId(userId)
                        .type(type)
                        .description(generateDescription(type, context))
                        .build());
                log.info("Awarded achievement={} to user={}", type, userId);
                newlyEarned.add(toResponse(type, saved));
            }
            return newlyEarned;
        } catch (Exception e) {
            log.warn("Achievement evaluation failed for user={}: {}", userId, e.getMessage());
            return List.of();
        }
    }

    private AchievementContext buildContext(Long userId) {
        List<Enrollment> enrollments = enrollmentRepository.findByUserId(userId);

        int completedLessonCount = 0;
        int completedCourseCount = 0;
        for (Enrollment enrollment : enrollments) {
            int completedForEnrollment = lessonProgressRepository.findByEnrollmentId(enrollment.getId()).size();
            completedLessonCount += completedForEnrollment;

            int totalLessons = courseClient.getLessons(enrollment.getCourseId()).size();
            if (totalLessons > 0 && completedForEnrollment >= totalLessons) {
                completedCourseCount++;
            }
        }

        String fullName = userLookupHelper.resolveFullName(userId, "Learner");
        int currentStreak = streakService.getStreak(userId).currentStreak();
        return new AchievementContext(
                userId, fullName, enrollments.size(), completedLessonCount, completedCourseCount, currentStreak);
    }

    private String generateDescription(AchievementType type, AchievementContext context) {
        String prompt = "Write one short, upbeat sentence (max 25 words) congratulating "
                + context.fullName() + " for earning the '" + type.getTitle()
                + "' achievement on an online learning platform: " + type.getDefaultDescription()
                + " Write only the sentence, no quotes, no preamble.";
        String description = aiTextGenerationService.generate(prompt).orElse(type.getDefaultDescription());
        return description.length() <= MAX_DESCRIPTION_CHARS
                ? description
                : description.substring(0, MAX_DESCRIPTION_CHARS);
    }

    private AchievementResponse toResponse(AchievementType type, Achievement earned) {
        if (earned == null) {
            return new AchievementResponse(type.name(), type.getTitle(), type.getDefaultDescription(), false, null);
        }
        return new AchievementResponse(type.name(), type.getTitle(), earned.getDescription(), true, earned.getEarnedAt());
    }
}
