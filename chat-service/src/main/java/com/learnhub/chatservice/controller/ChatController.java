package com.learnhub.chatservice.controller;

import com.learnhub.chatservice.dto.AttachmentResponse;
import com.learnhub.chatservice.dto.ChatMessageResponse;
import com.learnhub.chatservice.dto.ConversationIdResponse;
import com.learnhub.chatservice.dto.ConversationSummaryResponse;
import com.learnhub.chatservice.dto.CursorPageResponse;
import com.learnhub.chatservice.dto.EditMessageRequest;
import com.learnhub.chatservice.dto.PresenceResponse;
import com.learnhub.chatservice.dto.SendMessageRequest;
import com.learnhub.chatservice.service.ChatService;
import com.learnhub.chatservice.service.ConversationIdFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Tag(name = "Chat", description = "Student <-> Instructor messaging")
public class ChatController {

    private static final int DEFAULT_PAGE_SIZE = 30;

    private final ChatService chatService;
    private final ConversationIdFactory conversationIdFactory;

    @GetMapping("/conversations")
    @Operation(summary = "List a user's conversations, most recent first")
    public ResponseEntity<List<ConversationSummaryResponse>> getConversations(@RequestParam Long userId) {
        return ResponseEntity.ok(chatService.getConversations(userId));
    }

    @GetMapping("/conversations/id")
    @Operation(summary = "Resolve the deterministic conversation id for two participants")
    public ResponseEntity<ConversationIdResponse> resolveConversationId(@RequestParam Long userA, @RequestParam Long userB) {
        return ResponseEntity.ok(new ConversationIdResponse(conversationIdFactory.forParticipants(userA, userB)));
    }

    @GetMapping("/messages")
    @Operation(summary = "Page through a conversation's history, newest first")
    public ResponseEntity<CursorPageResponse<ChatMessageResponse>> getMessages(
            @RequestParam String conversationId,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false, defaultValue = "" + DEFAULT_PAGE_SIZE) int limit) {
        return ResponseEntity.ok(chatService.getMessages(conversationId, cursor, limit));
    }

    @PostMapping("/messages")
    @Operation(summary = "Send a message (also broadcast over WebSocket)")
    public ResponseEntity<ChatMessageResponse> sendMessage(@Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chatService.sendMessage(request));
    }

    @PatchMapping("/messages/{conversationId}/{messageId}")
    @Operation(summary = "Edit a message's content (also broadcast over WebSocket)")
    public ResponseEntity<ChatMessageResponse> editMessage(@PathVariable String conversationId, @PathVariable String messageId,
                                                             @Valid @RequestBody EditMessageRequest request) {
        return ResponseEntity.ok(chatService.editMessage(conversationId, messageId, request.senderId(), request.content()));
    }

    @DeleteMapping("/messages/{conversationId}/{messageId}")
    @Operation(summary = "Delete a message (soft delete, also broadcast over WebSocket)")
    public ResponseEntity<Void> deleteMessage(@PathVariable String conversationId, @PathVariable String messageId,
                                                @RequestParam Long senderId) {
        chatService.deleteMessage(conversationId, messageId, senderId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/conversations/{conversationId}/read")
    @Operation(summary = "Mark all of a user's unread messages in a conversation as read")
    public ResponseEntity<Void> markRead(@PathVariable String conversationId, @RequestParam Long userId) {
        chatService.markRead(conversationId, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(path = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a chat attachment ahead of sending the message that references it")
    public ResponseEntity<AttachmentResponse> uploadAttachment(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chatService.uploadAttachment(file));
    }

    @GetMapping("/presence")
    @Operation(summary = "Get online/last-seen presence for one or more users")
    public ResponseEntity<List<PresenceResponse>> getPresence(@RequestParam List<Long> userIds) {
        return ResponseEntity.ok(chatService.getPresence(userIds));
    }
}
