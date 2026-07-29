package com.learnhub.courseservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record LessonRequest(

        @NotBlank(message = "Title is required")
        String title,

        @Size(max = 5000, message = "Content must not exceed 5000 characters")
        String content,

        @PositiveOrZero(message = "Order must not be negative")
        int orderIndex,

        @PositiveOrZero(message = "Duration must not be negative")
        int durationMinutes
) {
}
