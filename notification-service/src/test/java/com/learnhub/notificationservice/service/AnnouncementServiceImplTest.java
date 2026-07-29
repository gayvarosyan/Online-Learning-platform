package com.learnhub.notificationservice.service;

import com.learnhub.notificationservice.client.UserClient;
import com.learnhub.notificationservice.client.UserDto;
import com.learnhub.notificationservice.dto.AnnouncementRequest;
import com.learnhub.notificationservice.email.TransactionalEmailService;
import com.learnhub.notificationservice.entity.NotificationType;
import com.learnhub.notificationservice.service.impl.AnnouncementServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnnouncementServiceImplTest {

    @Mock
    private UserClient userClient;

    @Mock
    private NotificationService notificationService;

    @Mock
    private TransactionalEmailService transactionalEmailService;

    @InjectMocks
    private AnnouncementServiceImpl announcementService;

    @Test
    void broadcast_sendsToAllManageableUsersWhenAudienceIsAll() {
        when(userClient.getManageableUsers()).thenReturn(List.of(
                new UserDto(1L, "student1", "s1@learnhub.com", "Student One", "STUDENT"),
                new UserDto(2L, "teacher1", "t1@learnhub.com", "Teacher One", "INSTRUCTOR")));

        int count = announcementService.broadcast(new AnnouncementRequest("New feature", "Check it out", "ALL"));

        assertThat(count).isEqualTo(2);
        verify(notificationService).record(eq(1L), eq("s1@learnhub.com"), eq(NotificationType.ANNOUNCEMENT), any());
        verify(notificationService).record(eq(2L), eq("t1@learnhub.com"), eq(NotificationType.ANNOUNCEMENT), any());
        verify(transactionalEmailService, times(2)).sendAnnouncement(any(), eq("New feature"), eq("Check it out"));
    }

    @Test
    void broadcast_filtersByAudienceRole() {
        when(userClient.getManageableUsers()).thenReturn(List.of(
                new UserDto(1L, "student1", "s1@learnhub.com", "Student One", "STUDENT"),
                new UserDto(2L, "teacher1", "t1@learnhub.com", "Teacher One", "INSTRUCTOR")));

        int count = announcementService.broadcast(new AnnouncementRequest("Instructor update", "FYI", "INSTRUCTOR"));

        assertThat(count).isEqualTo(1);
        verify(transactionalEmailService).sendAnnouncement("t1@learnhub.com", "Instructor update", "FYI");
        verify(transactionalEmailService, never()).sendAnnouncement(eq("s1@learnhub.com"), any(), any());
    }

    @Test
    void broadcast_defaultsToAllWhenAudienceBlank() {
        when(userClient.getManageableUsers()).thenReturn(List.of(
                new UserDto(1L, "student1", "s1@learnhub.com", "Student One", "STUDENT")));

        int count = announcementService.broadcast(new AnnouncementRequest("Update", "FYI", null));

        assertThat(count).isEqualTo(1);
    }

    @Test
    void broadcast_continuesWhenOneRecipientFails() {
        when(userClient.getManageableUsers()).thenReturn(List.of(
                new UserDto(1L, "student1", "s1@learnhub.com", "Student One", "STUDENT"),
                new UserDto(2L, "student2", "s2@learnhub.com", "Student Two", "STUDENT")));
        org.mockito.Mockito.doThrow(new RuntimeException("db down"))
                .when(notificationService).record(eq(1L), any(), any(), any());

        int count = announcementService.broadcast(new AnnouncementRequest("Update", "FYI", "ALL"));

        assertThat(count).isEqualTo(2);
        verify(transactionalEmailService).sendAnnouncement(eq("s2@learnhub.com"), any(), any());
    }
}
