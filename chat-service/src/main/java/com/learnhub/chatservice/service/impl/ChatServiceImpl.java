package com.learnhub.chatservice.service.impl;

import com.learnhub.chatservice.dto.AttachmentResponse;
import com.learnhub.chatservice.dto.ChatMessageResponse;
import com.learnhub.chatservice.dto.ConversationSummaryResponse;
import com.learnhub.chatservice.dto.CursorPageResponse;
import com.learnhub.chatservice.dto.PresenceResponse;
import com.learnhub.chatservice.dto.SendMessageRequest;
import com.learnhub.chatservice.entity.ChatMessage;
import com.learnhub.chatservice.entity.ConversationSummary;
import com.learnhub.chatservice.entity.MessageStatus;
import com.learnhub.chatservice.entity.PresenceStatus;
import com.learnhub.chatservice.entity.UserPresence;
import com.learnhub.chatservice.exception.ForbiddenOperationException;
import com.learnhub.chatservice.exception.ResourceNotFoundException;
import com.learnhub.chatservice.repository.ChatMessageRepository;
import com.learnhub.chatservice.repository.ConversationSummaryRepository;
import com.learnhub.chatservice.repository.MessagePage;
import com.learnhub.chatservice.repository.UserPresenceRepository;
import com.learnhub.chatservice.service.ChatMessageResponseFactory;
import com.learnhub.chatservice.service.ChatService;
import com.learnhub.chatservice.service.ConversationIdFactory;
import com.learnhub.chatservice.storage.StorageService;
import com.learnhub.chatservice.validation.AttachmentFileValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final String ATTACHMENT_KEY_PREFIX = "chat-attachments";
    private static final int PREVIEW_MAX_LENGTH = 140;

    private final ChatMessageRepository messageRepository;
    private final ConversationSummaryRepository summaryRepository;
    private final ConversationIdFactory conversationIdFactory;
    private final ChatMessageResponseFactory responseFactory;
    private final StorageService storageService;
    private final AttachmentFileValidator attachmentFileValidator;
    private final SimpMessagingTemplate messagingTemplate;
    private final UserPresenceRepository presenceRepository;

    private final Map<String, Long> sessionToUser = new ConcurrentHashMap<>();
    private final Map<Long, Set<String>> userSessions = new ConcurrentHashMap<>();

    @Override
    public ChatMessageResponse sendMessage(SendMessageRequest request) {
        String conversationId = conversationIdFactory.forParticipants(request.senderId(), request.recipientId());
        Instant now = Instant.now();
        String sortKey = String.format("%019d#%s", now.toEpochMilli(), UUID.randomUUID());

        ChatMessage message = ChatMessage.builder()
                .conversationId(conversationId)
                .sortKey(sortKey)
                .messageId(UUID.randomUUID().toString())
                .senderId(request.senderId())
                .recipientId(request.recipientId())
                .content(request.content())
                .attachmentKey(request.attachmentKey())
                .attachmentFileName(request.attachmentFileName())
                .status(MessageStatus.SENT.name())
                .sentAt(now.toString())
                .build();
        messageRepository.save(message);
        log.info("Sent message id={} conversation={} sender={}", message.getMessageId(), conversationId, request.senderId());

        updateConversationSummaries(message);

        ChatMessageResponse response = responseFactory.create(message);
        messagingTemplate.convertAndSend("/topic/conversations/" + conversationId, response);
        messagingTemplate.convertAndSend("/topic/users/" + request.recipientId() + "/inbox", response);
        return response;
    }

    @Override
    public ChatMessageResponse editMessage(String conversationId, String messageId, Long senderId, String content) {
        ChatMessage message = requireMessage(conversationId, messageId);
        requireSender(message, senderId);
        if (message.isDeleted()) {
            throw new ForbiddenOperationException("Cannot edit a deleted message");
        }

        message.setContent(content);
        message.setEditedAt(Instant.now().toString());
        messageRepository.update(message);
        log.info("Edited message id={} in conversation={}", messageId, conversationId);

        ChatMessageResponse response = responseFactory.create(message);
        messagingTemplate.convertAndSend("/topic/conversations/" + conversationId + "/updates", response);
        return response;
    }

    @Override
    public void deleteMessage(String conversationId, String messageId, Long senderId) {
        ChatMessage message = requireMessage(conversationId, messageId);
        requireSender(message, senderId);

        message.setDeleted(true);
        message.setContent(null);
        message.setAttachmentKey(null);
        message.setAttachmentFileName(null);
        messageRepository.update(message);
        log.info("Deleted message id={} in conversation={}", messageId, conversationId);

        messagingTemplate.convertAndSend("/topic/conversations/" + conversationId + "/updates", responseFactory.create(message));
    }

    private ChatMessage requireMessage(String conversationId, String messageId) {
        return messageRepository.findByMessageId(conversationId, messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found: " + messageId));
    }

    private void requireSender(ChatMessage message, Long senderId) {
        if (!message.getSenderId().equals(senderId)) {
            throw new ForbiddenOperationException("Only the sender can modify this message");
        }
    }

    @Override
    public CursorPageResponse<ChatMessageResponse> getMessages(String conversationId, String cursor, int limit) {
        MessagePage page = messageRepository.queryByConversation(conversationId, cursor, limit);
        List<ChatMessageResponse> content = page.items().stream().map(responseFactory::create).toList();
        return new CursorPageResponse<>(content, page.nextCursor(), page.hasMore());
    }

    @Override
    public List<ConversationSummaryResponse> getConversations(Long userId) {
        return summaryRepository.findByUser(userId).stream()
                .sorted(Comparator.comparing(ConversationSummary::getLastMessageAt).reversed())
                .map(s -> new ConversationSummaryResponse(s.getConversationId(), s.getOtherUserId(),
                        s.getLastMessagePreview(), s.getLastMessageAt(), s.getUnreadCount()))
                .toList();
    }

    @Override
    public void markRead(String conversationId, Long userId) {
        List<ChatMessage> unread = messageRepository.findUnreadForRecipient(conversationId, userId);
        unread.forEach(message -> {
            message.setStatus(MessageStatus.READ.name());
            messageRepository.update(message);
        });

        summaryRepository.find(userId, conversationId).ifPresent(summary -> {
            summary.setUnreadCount(0);
            summaryRepository.save(summary);
        });

        if (!unread.isEmpty()) {
            messagingTemplate.convertAndSend("/topic/conversations/" + conversationId + "/read", Map.of("readByUserId", userId));
            log.info("Marked {} messages read in conversation={} for user={}", unread.size(), conversationId, userId);
        }
    }

    @Override
    public AttachmentResponse uploadAttachment(MultipartFile file) {
        attachmentFileValidator.validate(file);
        String key = storageService.upload(file, ATTACHMENT_KEY_PREFIX);
        return new AttachmentResponse(key, file.getOriginalFilename(), storageService.getUrl(key));
    }

    @Override
    public PresenceResponse markOnline(Long userId, String sessionId) {
        sessionToUser.put(sessionId, userId);
        userSessions.computeIfAbsent(userId, id -> ConcurrentHashMap.newKeySet()).add(sessionId);

        UserPresence presence = UserPresence.builder()
                .userId(userId)
                .status(PresenceStatus.ONLINE.name())
                .lastSeenAt(Instant.now().toString())
                .build();
        presenceRepository.save(presence);
        log.info("User={} is now online (session={})", userId, sessionId);

        PresenceResponse response = toPresenceResponse(presence);
        messagingTemplate.convertAndSend("/topic/presence/" + userId, response);
        return response;
    }

    @Override
    public void markOffline(String sessionId) {
        Long userId = sessionToUser.remove(sessionId);
        if (userId == null) {
            return;
        }
        Set<String> sessions = userSessions.get(userId);
        if (sessions != null) {
            sessions.remove(sessionId);
            if (!sessions.isEmpty()) {
                return;
            }
            userSessions.remove(userId);
        }

        UserPresence presence = UserPresence.builder()
                .userId(userId)
                .status(PresenceStatus.OFFLINE.name())
                .lastSeenAt(Instant.now().toString())
                .build();
        presenceRepository.save(presence);
        log.info("User={} is now offline (session={})", userId, sessionId);

        messagingTemplate.convertAndSend("/topic/presence/" + userId, toPresenceResponse(presence));
    }

    @Override
    public PresenceResponse getPresence(Long userId) {
        return presenceRepository.find(userId)
                .map(this::toPresenceResponse)
                .orElse(new PresenceResponse(userId, PresenceStatus.OFFLINE.name(), null));
    }

    @Override
    public List<PresenceResponse> getPresence(List<Long> userIds) {
        return userIds.stream().map(this::getPresence).toList();
    }

    private PresenceResponse toPresenceResponse(UserPresence presence) {
        return new PresenceResponse(presence.getUserId(), presence.getStatus(), presence.getLastSeenAt());
    }

    private void updateConversationSummaries(ChatMessage message) {
        String preview = previewFor(message);
        upsertSummary(message.getSenderId(), message.getRecipientId(), message.getConversationId(), preview, message.getSentAt(), false);
        upsertSummary(message.getRecipientId(), message.getSenderId(), message.getConversationId(), preview, message.getSentAt(), true);
    }

    private void upsertSummary(Long ownerId, Long otherUserId, String conversationId, String preview, String lastMessageAt, boolean incrementUnread) {
        int unreadCount = summaryRepository.find(ownerId, conversationId).map(ConversationSummary::getUnreadCount).orElse(0);
        if (incrementUnread) {
            unreadCount++;
        }
        summaryRepository.save(ConversationSummary.builder()
                .userId(ownerId)
                .conversationId(conversationId)
                .otherUserId(otherUserId)
                .lastMessagePreview(preview)
                .lastMessageAt(lastMessageAt)
                .unreadCount(unreadCount)
                .build());
    }

    private String previewFor(ChatMessage message) {
        if (StringUtils.hasText(message.getContent())) {
            String content = message.getContent().trim();
            return content.length() > PREVIEW_MAX_LENGTH ? content.substring(0, PREVIEW_MAX_LENGTH) + "…" : content;
        }
        if (StringUtils.hasText(message.getAttachmentFileName())) {
            return "📎 " + message.getAttachmentFileName();
        }
        return "";
    }
}
