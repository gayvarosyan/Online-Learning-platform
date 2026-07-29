package com.learnhub.chatservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(
        @NotNull(message = "Sender id is required")
        Long senderId,

        @NotNull(message = "Recipient id is required")
        Long recipientId,

        @Size(max = 4000, message = "Message must be at most 4000 characters")
        String content,

        String attachmentKey,

        String attachmentFileName
) {
}
