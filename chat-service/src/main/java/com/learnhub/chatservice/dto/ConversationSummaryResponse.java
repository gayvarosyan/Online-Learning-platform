package com.learnhub.chatservice.dto;

public record ConversationSummaryResponse(
        String conversationId,
        Long otherUserId,
        String lastMessagePreview,
        String lastMessageAt,
        int unreadCount
) {
}
