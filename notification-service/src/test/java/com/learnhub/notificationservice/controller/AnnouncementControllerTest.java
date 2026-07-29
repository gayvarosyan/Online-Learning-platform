package com.learnhub.notificationservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.notificationservice.dto.AnnouncementRequest;
import com.learnhub.notificationservice.service.AnnouncementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AnnouncementController.class)
class AnnouncementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AnnouncementService announcementService;

    @Test
    void broadcast_returns200WithRecipientCount() throws Exception {
        when(announcementService.broadcast(any())).thenReturn(3);

        mockMvc.perform(post("/api/notifications/announcements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnnouncementRequest("Update", "Message body", "ALL"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipientCount").value(3));
    }

    @Test
    void broadcast_returns400OnBlankSubject() throws Exception {
        mockMvc.perform(post("/api/notifications/announcements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnnouncementRequest("", "Message body", "ALL"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void broadcast_returns400OnInvalidAudience() throws Exception {
        mockMvc.perform(post("/api/notifications/announcements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnnouncementRequest("Update", "Message body", "EVERYONE"))))
                .andExpect(status().isBadRequest());
    }
}
