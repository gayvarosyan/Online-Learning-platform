package com.learnhub.enrollmentservice.achievement;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

import static com.learnhub.enrollmentservice.achievement.AchievementType.COURSE_COLLECTOR;
import static com.learnhub.enrollmentservice.achievement.AchievementType.COURSE_FINISHER;
import static com.learnhub.enrollmentservice.achievement.AchievementType.EAGER_LEARNER;
import static com.learnhub.enrollmentservice.achievement.AchievementType.FIRST_STEPS;
import static com.learnhub.enrollmentservice.achievement.AchievementType.LESSON_LEGEND;
import static com.learnhub.enrollmentservice.achievement.AchievementType.LESSON_MASTER;
import static com.learnhub.enrollmentservice.achievement.AchievementType.STREAK_CHAMPION;
import static com.learnhub.enrollmentservice.achievement.AchievementType.STREAK_KEEPER;
import static com.learnhub.enrollmentservice.achievement.AchievementType.STREAK_STARTER;
import static com.learnhub.enrollmentservice.achievement.AchievementType.WELCOME_ABOARD;

@Configuration
public class AchievementRuleConfig {

    @Bean
    public List<AchievementRule> achievementRules() {
        return List.of(
                new ThresholdAchievementRule(WELCOME_ABOARD, AchievementContext::enrollmentCount, 1),
                new ThresholdAchievementRule(EAGER_LEARNER, AchievementContext::enrollmentCount, 5),
                new ThresholdAchievementRule(FIRST_STEPS, AchievementContext::completedLessonCount, 1),
                new ThresholdAchievementRule(LESSON_MASTER, AchievementContext::completedLessonCount, 10),
                new ThresholdAchievementRule(LESSON_LEGEND, AchievementContext::completedLessonCount, 50),
                new ThresholdAchievementRule(COURSE_FINISHER, AchievementContext::completedCourseCount, 1),
                new ThresholdAchievementRule(COURSE_COLLECTOR, AchievementContext::completedCourseCount, 3),
                new ThresholdAchievementRule(STREAK_STARTER, AchievementContext::currentStreak, 3),
                new ThresholdAchievementRule(STREAK_KEEPER, AchievementContext::currentStreak, 7),
                new ThresholdAchievementRule(STREAK_CHAMPION, AchievementContext::currentStreak, 30)
        );
    }
}
