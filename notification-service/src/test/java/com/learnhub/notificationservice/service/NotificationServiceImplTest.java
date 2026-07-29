package com.learnhub.notificationservice.service;

import com.learnhub.notificationservice.entity.Notification;
import com.learnhub.notificationservice.entity.NotificationType;
import com.learnhub.notificationservice.exception.ResourceNotFoundException;
import com.learnhub.notificationservice.mapper.NotificationMapper;
import com.learnhub.notificationservice.repository.NotificationRepository;
import com.learnhub.notificationservice.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationMapper notificationMapper;

    @Mock
    private NotificationStreamService notificationStreamService;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    @Test
    void record_persistsNotification() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        notificationService.record(1L, "john@learnhub.com", NotificationType.USER_WELCOME, "Welcome");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getUserId()).isEqualTo(1L);
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getRecipient()).isEqualTo("john@learnhub.com");
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getType()).isEqualTo(NotificationType.USER_WELCOME);
    }

    @Test
    void getById_throwsWhenMissing() {
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
