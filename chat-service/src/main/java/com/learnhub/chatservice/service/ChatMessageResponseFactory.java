package com.learnhub.chatservice.service;

import com.learnhub.chatservice.dto.ChatMessageResponse;
import com.learnhub.chatservice.entity.ChatMessage;
import com.learnhub.chatservice.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatMessageResponseFactory {

    private final StorageService storageService;

    public ChatMessageResponse create(ChatMessage message) {
        return new ChatMessageResponse(message.getMessageId(), message.getConversationId(), message.getSenderId(),
                message.getRecipientId(), message.getContent(), message.getAttachmentFileName(),
                storageService.getUrl(message.getAttachmentKey()), message.getStatus(), message.getSentAt(),
                message.getEditedAt() != null, message.isDeleted());
    }
}
