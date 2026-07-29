package com.learnhub.chatservice.service;

import com.learnhub.chatservice.dto.AttachmentResponse;
import com.learnhub.chatservice.dto.ChatMessageResponse;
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
import com.learnhub.chatservice.service.impl.ChatServiceImpl;
import com.learnhub.chatservice.storage.StorageService;
import com.learnhub.chatservice.validation.AttachmentFileValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceImplTest {

    @Mock
    private ChatMessageRepository messageRepository;

    @Mock
    private ConversationSummaryRepository summaryRepository;

    @Mock
    private StorageService storageService;

    @Mock
    private AttachmentFileValidator attachmentFileValidator;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Mock
    private UserPresenceRepository presenceRepository;

    private ChatServiceImpl chatService;

    @BeforeEach
    void setUp() {
        chatService = new ChatServiceImpl(messageRepository, summaryRepository, new ConversationIdFactory(),
                new ChatMessageResponseFactory(storageService), storageService, attachmentFileValidator, messagingTemplate,
                presenceRepository);
    }

    @Test
    void sendMessage_derivesConversationIdRegardlessOfDirection() {
        SendMessageRequest request = new SendMessageRequest(5L, 1L, "Hello!", null, null);
        when(summaryRepository.find(any(), anyString())).thenReturn(Optional.empty());

        ChatMessageResponse response = chatService.sendMessage(request);

        assertThat(response.conversationId()).isEqualTo("1-5");
        assertThat(response.status()).isEqualTo("SENT");
        assertThat(response.content()).isEqualTo("Hello!");
    }

    @Test
    void sendMessage_savesAndBroadcastsToConversationAndRecipientInbox() {
        SendMessageRequest request = new SendMessageRequest(1L, 5L, "Hi", null, null);
        when(summaryRepository.find(any(), anyString())).thenReturn(Optional.empty());

        chatService.sendMessage(request);

        verify(messageRepository).save(any(ChatMessage.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/conversations/1-5"), any(ChatMessageResponse.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/users/5/inbox"), any(ChatMessageResponse.class));
    }

    @Test
    void sendMessage_incrementsUnreadOnlyForRecipient() {
        SendMessageRequest request = new SendMessageRequest(1L, 5L, "Hi", null, null);
        when(summaryRepository.find(1L, "1-5")).thenReturn(Optional.empty());
        when(summaryRepository.find(5L, "1-5")).thenReturn(Optional.of(
                ConversationSummary.builder().userId(5L).conversationId("1-5").unreadCount(2).build()));

        chatService.sendMessage(request);

        ArgumentCaptor<ConversationSummary> captor = ArgumentCaptor.forClass(ConversationSummary.class);
        verify(summaryRepository, times(2)).save(captor.capture());

        ConversationSummary senderSummary = captor.getAllValues().stream().filter(s -> s.getUserId().equals(1L)).findFirst().orElseThrow();
        ConversationSummary recipientSummary = captor.getAllValues().stream().filter(s -> s.getUserId().equals(5L)).findFirst().orElseThrow();

        assertThat(senderSummary.getUnreadCount()).isZero();
        assertThat(recipientSummary.getUnreadCount()).isEqualTo(3);
    }

    @Test
    void getMessages_mapsRepositoryPageToResponse() {
        ChatMessage message = ChatMessage.builder()
                .conversationId("1-5").sortKey("k").messageId("m1").senderId(1L).recipientId(5L)
                .content("Hi").status(MessageStatus.SENT.name()).sentAt("2026-01-01T00:00:00Z").build();
        when(messageRepository.queryByConversation("1-5", null, 30))
                .thenReturn(new MessagePage(List.of(message), "cursor-1", true));

        CursorPageResponse<ChatMessageResponse> result = chatService.getMessages("1-5", null, 30);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).messageId()).isEqualTo("m1");
        assertThat(result.nextCursor()).isEqualTo("cursor-1");
        assertThat(result.hasMore()).isTrue();
    }

    @Test
    void markRead_updatesUnreadMessagesAndResetsSummary() {
        ChatMessage unread1 = ChatMessage.builder().conversationId("1-5").sortKey("a").messageId("m1")
                .senderId(1L).recipientId(5L).status(MessageStatus.SENT.name()).build();
        ChatMessage unread2 = ChatMessage.builder().conversationId("1-5").sortKey("b").messageId("m2")
                .senderId(1L).recipientId(5L).status(MessageStatus.SENT.name()).build();
        when(messageRepository.findUnreadForRecipient("1-5", 5L)).thenReturn(List.of(unread1, unread2));
        when(summaryRepository.find(5L, "1-5")).thenReturn(Optional.of(
                ConversationSummary.builder().userId(5L).conversationId("1-5").unreadCount(2).build()));

        chatService.markRead("1-5", 5L);

        verify(messageRepository, times(2)).update(any(ChatMessage.class));
        assertThat(unread1.getStatus()).isEqualTo("READ");
        assertThat(unread2.getStatus()).isEqualTo("READ");

        ArgumentCaptor<ConversationSummary> captor = ArgumentCaptor.forClass(ConversationSummary.class);
        verify(summaryRepository).save(captor.capture());
        assertThat(captor.getValue().getUnreadCount()).isZero();

        verify(messagingTemplate).convertAndSend(eq("/topic/conversations/1-5/read"), any(Object.class));
    }

    @Test
    void markRead_doesNothingWhenNoUnreadMessages() {
        when(messageRepository.findUnreadForRecipient("1-5", 5L)).thenReturn(List.of());
        when(summaryRepository.find(5L, "1-5")).thenReturn(Optional.empty());

        chatService.markRead("1-5", 5L);

        verify(messageRepository, never()).update(any());
        verify(messagingTemplate, never()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void uploadAttachment_validatesAndReturnsResponse() {
        MultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", "bytes".getBytes());
        when(storageService.upload(file, "chat-attachments")).thenReturn("chat-attachments/abc.png");
        when(storageService.getUrl("chat-attachments/abc.png")).thenReturn("https://signed-url");

        AttachmentResponse response = chatService.uploadAttachment(file);

        assertThat(response.key()).isEqualTo("chat-attachments/abc.png");
        assertThat(response.fileName()).isEqualTo("photo.png");
        assertThat(response.url()).isEqualTo("https://signed-url");
        verify(attachmentFileValidator).validate(file);
    }

    @Test
    void markOnline_savesPresenceAndBroadcasts() {
        PresenceResponse response = chatService.markOnline(5L, "session-1");

        assertThat(response.userId()).isEqualTo(5L);
        assertThat(response.status()).isEqualTo(PresenceStatus.ONLINE.name());

        ArgumentCaptor<UserPresence> captor = ArgumentCaptor.forClass(UserPresence.class);
        verify(presenceRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(PresenceStatus.ONLINE.name());
        verify(messagingTemplate).convertAndSend(eq("/topic/presence/5"), any(Object.class));
    }

    @Test
    void markOffline_savesOfflinePresenceWhenLastSessionEnds() {
        chatService.markOnline(5L, "session-1");

        chatService.markOffline("session-1");

        ArgumentCaptor<UserPresence> captor = ArgumentCaptor.forClass(UserPresence.class);
        verify(presenceRepository, times(2)).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(PresenceStatus.OFFLINE.name());
        verify(messagingTemplate, times(2)).convertAndSend(eq("/topic/presence/5"), any(Object.class));
    }

    @Test
    void markOffline_staysOnlineWhileAnotherSessionForSameUserIsActive() {
        chatService.markOnline(5L, "session-1");
        chatService.markOnline(5L, "session-2");

        chatService.markOffline("session-1");

        verify(presenceRepository, times(2)).save(any(UserPresence.class));
        verify(messagingTemplate, times(2)).convertAndSend(eq("/topic/presence/5"), any(Object.class));
    }

    @Test
    void markOffline_doesNothingForUnknownSession() {
        chatService.markOffline("unknown-session");

        verify(presenceRepository, never()).save(any());
        verify(messagingTemplate, never()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void getPresence_returnsOfflineWithNoLastSeenWhenNeverRecorded() {
        when(presenceRepository.find(9L)).thenReturn(Optional.empty());

        PresenceResponse response = chatService.getPresence(9L);

        assertThat(response.userId()).isEqualTo(9L);
        assertThat(response.status()).isEqualTo(PresenceStatus.OFFLINE.name());
        assertThat(response.lastSeenAt()).isNull();
    }

    @Test
    void getPresence_batchDelegatesToSingleLookup() {
        when(presenceRepository.find(1L)).thenReturn(Optional.of(
                UserPresence.builder().userId(1L).status("ONLINE").lastSeenAt("now").build()));
        when(presenceRepository.find(2L)).thenReturn(Optional.empty());

        List<PresenceResponse> responses = chatService.getPresence(List.of(1L, 2L));

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).status()).isEqualTo("ONLINE");
        assertThat(responses.get(1).status()).isEqualTo(PresenceStatus.OFFLINE.name());
    }

    @Test
    void editMessage_updatesContentAndBroadcastsToUpdatesTopic() {
        ChatMessage message = ChatMessage.builder()
                .conversationId("1-5").sortKey("k1").messageId("m1").senderId(1L).recipientId(5L)
                .content("Hi").status("SENT").sentAt("2026-01-01T00:00:00Z").build();
        when(messageRepository.findByMessageId("1-5", "m1")).thenReturn(Optional.of(message));

        ChatMessageResponse response = chatService.editMessage("1-5", "m1", 1L, "Updated");

        assertThat(response.content()).isEqualTo("Updated");
        assertThat(response.edited()).isTrue();
        verify(messageRepository).update(message);
        verify(messagingTemplate).convertAndSend(eq("/topic/conversations/1-5/updates"), any(ChatMessageResponse.class));
    }

    @Test
    void editMessage_throwsWhenCallerIsNotSender() {
        ChatMessage message = ChatMessage.builder()
                .conversationId("1-5").sortKey("k1").messageId("m1").senderId(1L).recipientId(5L)
                .content("Hi").status("SENT").sentAt("2026-01-01T00:00:00Z").build();
        when(messageRepository.findByMessageId("1-5", "m1")).thenReturn(Optional.of(message));

        assertThatThrownBy(() -> chatService.editMessage("1-5", "m1", 9L, "Updated"))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(messageRepository, never()).update(any());
    }

    @Test
    void editMessage_throwsWhenMessageAlreadyDeleted() {
        ChatMessage message = ChatMessage.builder()
                .conversationId("1-5").sortKey("k1").messageId("m1").senderId(1L).recipientId(5L)
                .deleted(true).status("SENT").sentAt("2026-01-01T00:00:00Z").build();
        when(messageRepository.findByMessageId("1-5", "m1")).thenReturn(Optional.of(message));

        assertThatThrownBy(() -> chatService.editMessage("1-5", "m1", 1L, "Updated"))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void editMessage_throwsNotFoundWhenMessageMissing() {
        when(messageRepository.findByMessageId("1-5", "missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> chatService.editMessage("1-5", "missing", 1L, "Updated"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteMessage_clearsContentAndBroadcasts() {
        ChatMessage message = ChatMessage.builder()
                .conversationId("1-5").sortKey("k1").messageId("m1").senderId(1L).recipientId(5L)
                .content("Hi").attachmentKey("key").attachmentFileName("file.png")
                .status("SENT").sentAt("2026-01-01T00:00:00Z").build();
        when(messageRepository.findByMessageId("1-5", "m1")).thenReturn(Optional.of(message));

        chatService.deleteMessage("1-5", "m1", 1L);

        assertThat(message.isDeleted()).isTrue();
        assertThat(message.getContent()).isNull();
        assertThat(message.getAttachmentKey()).isNull();
        verify(messageRepository).update(message);
        verify(messagingTemplate).convertAndSend(eq("/topic/conversations/1-5/updates"), any(ChatMessageResponse.class));
    }

    @Test
    void deleteMessage_throwsWhenCallerIsNotSender() {
        ChatMessage message = ChatMessage.builder()
                .conversationId("1-5").sortKey("k1").messageId("m1").senderId(1L).recipientId(5L)
                .content("Hi").status("SENT").sentAt("2026-01-01T00:00:00Z").build();
        when(messageRepository.findByMessageId("1-5", "m1")).thenReturn(Optional.of(message));

        assertThatThrownBy(() -> chatService.deleteMessage("1-5", "m1", 9L))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(messageRepository, never()).update(any());
    }
}
