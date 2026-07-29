package com.learnhub.chatservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EditMessageRequest(

        @NotNull(message = "Sender id is required")
        Long senderId,

        @NotBlank(message = "Content is required")
        String content
) {
}
