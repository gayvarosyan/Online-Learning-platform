package com.learnhub.enrollmentservice.achievement;

import lombok.Getter;

@Getter
public enum AchievementType {

    WELCOME_ABOARD("Welcome Aboard", "You enrolled in your first course. Your learning journey begins!"),
    EAGER_LEARNER("Eager Learner", "You've enrolled in 5 courses. Curiosity looks good on you!"),
    FIRST_STEPS("First Steps", "You completed your first lesson. Great start!"),
    LESSON_MASTER("Lesson Master", "You've completed 10 lessons. You're building real momentum!"),
    LESSON_LEGEND("Lesson Legend", "You've completed 50 lessons. Truly impressive dedication!"),
    COURSE_FINISHER("Course Finisher", "You completed your first course. Well done!"),
    COURSE_COLLECTOR("Course Collector", "You've completed 3 courses. A well-rounded learner!"),
    STREAK_STARTER("Streak Starter", "You've learned 3 days in a row. Momentum is building!"),
    STREAK_KEEPER("Streak Keeper", "You've learned 7 days in a row. That's a full week of dedication!"),
    STREAK_CHAMPION("Streak Champion", "You've learned 30 days in a row. Truly unstoppable!");

    private final String title;
    private final String defaultDescription;

    AchievementType(String title, String defaultDescription) {
        this.title = title;
        this.defaultDescription = defaultDescription;
    }
}
