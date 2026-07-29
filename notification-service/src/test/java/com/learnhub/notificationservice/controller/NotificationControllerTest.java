package com.learnhub.notificationservice.controller;

import com.learnhub.notificationservice.dto.NotificationResponse;
import com.learnhub.notificationservice.entity.NotificationType;
import com.learnhub.notificationservice.service.NotificationService;
import com.learnhub.notificationservice.service.NotificationStreamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationController.class)
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    @MockBean
    private NotificationStreamService notificationStreamService;

    @Test
    void getAll_returnsNotifications() throws Exception {
        when(notificationService.getAll()).thenReturn(List.of(
                new NotificationResponse(1L, 1L, "john@learnhub.com", NotificationType.USER_WELCOME, "Welcome", Instant.now())));

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].recipient").value("john@learnhub.com"));
    }

    @Test
    void list_filtersByUserWhenUserIdProvided() throws Exception {
        when(notificationService.getByUser(7L)).thenReturn(List.of(
                new NotificationResponse(2L, 7L, "me@learnhub.com", NotificationType.PAYMENT_RECEIPT, "Receipt", Instant.now())));

        mockMvc.perform(get("/api/notifications?userId=7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(7));
    }
}
