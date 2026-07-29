package com.learnhub.chatservice.service;

import com.learnhub.chatservice.dto.AttachmentResponse;
import com.learnhub.chatservice.dto.ChatMessageResponse;
import com.learnhub.chatservice.dto.ConversationSummaryResponse;
import com.learnhub.chatservice.dto.CursorPageResponse;
import com.learnhub.chatservice.dto.PresenceResponse;
import com.learnhub.chatservice.dto.SendMessageRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ChatService {

    ChatMessageResponse sendMessage(SendMessageRequest request);

    ChatMessageResponse editMessage(String conversationId, String messageId, Long senderId, String content);

    void deleteMessage(String conversationId, String messageId, Long senderId);

    CursorPageResponse<ChatMessageResponse> getMessages(String conversationId, String cursor, int limit);

    List<ConversationSummaryResponse> getConversations(Long userId);

    void markRead(String conversationId, Long userId);

    AttachmentResponse uploadAttachment(MultipartFile file);

    PresenceResponse markOnline(Long userId, String sessionId);

    void markOffline(String sessionId);

    PresenceResponse getPresence(Long userId);

    List<PresenceResponse> getPresence(List<Long> userIds);
}
