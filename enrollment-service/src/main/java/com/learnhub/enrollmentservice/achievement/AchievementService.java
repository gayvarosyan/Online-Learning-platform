package com.learnhub.enrollmentservice.achievement;

import java.util.List;

public interface AchievementService {

    List<AchievementResponse> getCatalogForUser(Long userId);

    List<AchievementResponse> evaluateAndAward(Long userId);
}
