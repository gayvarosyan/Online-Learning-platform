package com.learnhub.chatservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.chatservice.dto.AttachmentResponse;
import com.learnhub.chatservice.dto.ChatMessageResponse;
import com.learnhub.chatservice.dto.ConversationSummaryResponse;
import com.learnhub.chatservice.dto.CursorPageResponse;
import com.learnhub.chatservice.dto.EditMessageRequest;
import com.learnhub.chatservice.dto.SendMessageRequest;
import com.learnhub.chatservice.exception.ForbiddenOperationException;
import com.learnhub.chatservice.exception.ResourceNotFoundException;
import com.learnhub.chatservice.service.ChatService;
import com.learnhub.chatservice.service.ConversationIdFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
@Import(ConversationIdFactory.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ChatService chatService;

    @Test
    void getConversations_returns200() throws Exception {
        when(chatService.getConversations(1L)).thenReturn(List.of(
                new ConversationSummaryResponse("1-5", 5L, "Hi", "2026-01-01T00:00:00Z", 2)));

        mockMvc.perform(get("/api/chat/conversations").param("userId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].conversationId").value("1-5"))
                .andExpect(jsonPath("$[0].unreadCount").value(2));
    }

    @Test
    void resolveConversationId_isOrderIndependent() throws Exception {
        mockMvc.perform(get("/api/chat/conversations/id").param("userA", "5").param("userB", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value("1-5"));
    }

    @Test
    void getMessages_returns200WithCursorPage() throws Exception {
        ChatMessageResponse message = new ChatMessageResponse("m1", "1-5", 1L, 5L, "Hi", null, null, "SENT", "2026-01-01T00:00:00Z", false, false);
        when(chatService.getMessages(eq("1-5"), eq(null), eq(30))).thenReturn(new CursorPageResponse<>(List.of(message), null, false));

        mockMvc.perform(get("/api/chat/messages").param("conversationId", "1-5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].messageId").value("m1"))
                .andExpect(jsonPath("$.hasMore").value(false));
    }

    @Test
    void sendMessage_returns201() throws Exception {
        SendMessageRequest request = new SendMessageRequest(1L, 5L, "Hi", null, null);
        when(chatService.sendMessage(any())).thenReturn(
                new ChatMessageResponse("m1", "1-5", 1L, 5L, "Hi", null, null, "SENT", "2026-01-01T00:00:00Z", false, false));

        mockMvc.perform(post("/api/chat/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.messageId").value("m1"));
    }

    @Test
    void sendMessage_returns400WhenSenderMissing() throws Exception {
        SendMessageRequest invalid = new SendMessageRequest(null, 5L, "Hi", null, null);

        mockMvc.perform(post("/api/chat/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void editMessage_returns200() throws Exception {
        EditMessageRequest request = new EditMessageRequest(1L, "Updated text");
        when(chatService.editMessage("1-5", "m1", 1L, "Updated text")).thenReturn(
                new ChatMessageResponse("m1", "1-5", 1L, 5L, "Updated text", null, null, "SENT", "2026-01-01T00:00:00Z", true, false));

        mockMvc.perform(patch("/api/chat/messages/1-5/m1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Updated text"))
                .andExpect(jsonPath("$.edited").value(true));
    }

    @Test
    void editMessage_returns403WhenNotSender() throws Exception {
        EditMessageRequest request = new EditMessageRequest(9L, "Updated text");
        when(chatService.editMessage("1-5", "m1", 9L, "Updated text"))
                .thenThrow(new ForbiddenOperationException("Only the sender can modify this message"));

        mockMvc.perform(patch("/api/chat/messages/1-5/m1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void editMessage_returns404WhenMessageMissing() throws Exception {
        EditMessageRequest request = new EditMessageRequest(1L, "Updated text");
        when(chatService.editMessage("1-5", "missing", 1L, "Updated text"))
                .thenThrow(new ResourceNotFoundException("Message not found: missing"));

        mockMvc.perform(patch("/api/chat/messages/1-5/missing")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteMessage_returns204() throws Exception {
        mockMvc.perform(delete("/api/chat/messages/1-5/m1").param("senderId", "1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void markRead_returns204() throws Exception {
        mockMvc.perform(patch("/api/chat/conversations/1-5/read").param("userId", "5"))
                .andExpect(status().isNoContent());
    }

    @Test
    void uploadAttachment_returns201() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", "bytes".getBytes());
        when(chatService.uploadAttachment(any())).thenReturn(new AttachmentResponse("chat-attachments/abc.png", "photo.png", "https://signed-url"));

        mockMvc.perform(multipart("/api/chat/attachments").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value("https://signed-url"));
    }
}
