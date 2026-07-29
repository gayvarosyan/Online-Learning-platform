package com.learnhub.enrollmentservice.assistant;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.enrollmentservice.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AssistantControllerTest {

    private final AssistantService assistantService = Mockito.mock(AssistantService.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AssistantController(assistantService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getHistory_returns200() throws Exception {
        when(assistantService.getHistory(9L)).thenReturn(List.of(
                new ChatMessageResponse("USER", "hi", Instant.now())));

        mockMvc.perform(get("/api/assistant/history").param("userId", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void chat_returns200WithReply() throws Exception {
        when(assistantService.chat(eq(9L), eq("Hello"))).thenReturn(
                new ChatMessageResponse("ASSISTANT", "Hi! How can I help?", Instant.now()));

        mockMvc.perform(post("/api/assistant/chat")
                        .param("userId", "9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChatRequest("Hello"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ASSISTANT"))
                .andExpect(jsonPath("$.content").value("Hi! How can I help?"));
    }

    @Test
    void chat_returns400WhenMessageBlank() throws Exception {
        mockMvc.perform(post("/api/assistant/chat")
                        .param("userId", "9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChatRequest(""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void explainLesson_returns200() throws Exception {
        when(assistantService.explainLesson(9L, 2L, 5L)).thenReturn(
                new ChatMessageResponse("ASSISTANT", "This lesson covers...", Instant.now()));

        mockMvc.perform(post("/api/assistant/explain-lesson")
                        .param("userId", "9").param("courseId", "2").param("lessonId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("This lesson covers..."));
    }

    @Test
    void summarizeMaterial_returns200() throws Exception {
        when(assistantService.summarizeMaterial(9L, 5L, 3L)).thenReturn(
                new ChatMessageResponse("ASSISTANT", "Summary here", Instant.now()));

        mockMvc.perform(post("/api/assistant/summarize-material")
                        .param("userId", "9").param("lessonId", "5").param("materialId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Summary here"));
    }

    @Test
    void recommend_returns200() throws Exception {
        when(assistantService.recommend(9L)).thenReturn(
                new ChatMessageResponse("ASSISTANT", "Try lesson 2 next!", Instant.now()));

        mockMvc.perform(post("/api/assistant/recommend").param("userId", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Try lesson 2 next!"));
    }
}
