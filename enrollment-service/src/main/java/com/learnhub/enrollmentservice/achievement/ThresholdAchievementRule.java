package com.learnhub.enrollmentservice.achievement;

import java.util.function.ToIntFunction;

public record ThresholdAchievementRule(
        AchievementType type,
        ToIntFunction<AchievementContext> metric,
        int threshold
) implements AchievementRule {

    @Override
    public boolean isSatisfied(AchievementContext context) {
        return metric.applyAsInt(context) >= threshold;
    }
}
