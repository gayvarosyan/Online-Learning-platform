package com.learnhub.enrollmentservice.achievement;

public interface AchievementRule {

    AchievementType type();

    boolean isSatisfied(AchievementContext context);
}
