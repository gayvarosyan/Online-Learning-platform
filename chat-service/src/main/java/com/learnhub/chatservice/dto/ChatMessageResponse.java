package com.learnhub.chatservice.dto;

public record ChatMessageResponse(
        String messageId,
        String conversationId,
        Long senderId,
        Long recipientId,
        String content,
        String attachmentFileName,
        String attachmentUrl,
        String status,
        String sentAt,
        boolean edited,
        boolean deleted
) {
}
