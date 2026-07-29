package com.learnhub.notificationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AnnouncementRequest(
        @NotBlank(message = "Subject is required")
        @Size(max = 200, message = "Subject must be at most 200 characters")
        String subject,

        @NotBlank(message = "Message is required")
        @Size(max = 5000, message = "Message must be at most 5000 characters")
        String message,

        @Pattern(regexp = "ALL|STUDENT|INSTRUCTOR", message = "Audience must be ALL, STUDENT, or INSTRUCTOR")
        String audience
) {
}
