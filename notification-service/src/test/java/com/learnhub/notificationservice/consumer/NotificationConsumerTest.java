package com.learnhub.notificationservice.consumer;

import com.learnhub.notificationservice.client.CourseClient;
import com.learnhub.notificationservice.client.CourseDto;
import com.learnhub.notificationservice.client.UserClient;
import com.learnhub.notificationservice.client.UserDto;
import com.learnhub.notificationservice.email.TransactionalEmailService;
import com.learnhub.notificationservice.entity.NotificationType;
import com.learnhub.notificationservice.event.EnrollmentCreatedEvent;
import com.learnhub.notificationservice.event.PasswordResetRequestedEvent;
import com.learnhub.notificationservice.event.PaymentCompletedEvent;
import com.learnhub.notificationservice.event.UserCreatedEvent;
import com.learnhub.notificationservice.exception.RemoteServiceException;
import com.learnhub.notificationservice.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationConsumerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private TransactionalEmailService transactionalEmailService;

    @Mock
    private UserClient userClient;

    @Mock
    private CourseClient courseClient;

    @InjectMocks
    private NotificationConsumer consumer;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(consumer, "frontendUrl", "http://localhost:4200");
    }

    @Test
    void onUserCreated_recordsWelcomeNotificationAndSendsEmail() {
        consumer.onUserCreated(new UserCreatedEvent(1L, "johndoe", "john@learnhub.com", "John Doe"));

        verify(notificationService).record(eq(1L), eq("john@learnhub.com"), eq(NotificationType.USER_WELCOME), contains("John Doe"));
        verify(transactionalEmailService).sendWelcomeEmail("john@learnhub.com", "John Doe");
    }

    @Test
    void onEnrollmentCreated_recordsConfirmationAndSendsEmail() {
        consumer.onEnrollmentCreated(new EnrollmentCreatedEvent(5L, 1L, 2L, "john@learnhub.com", "Java Basics"));

        verify(notificationService).record(eq(1L), eq("john@learnhub.com"), eq(NotificationType.ENROLLMENT_CONFIRMATION), contains("Java Basics"));
        verify(transactionalEmailService).sendEnrollmentConfirmation("john@learnhub.com", "Java Basics");
    }

    @Test
    void onPaymentCompleted_recordsReceiptAndSendsEmailWithEnrichedData() {
        when(userClient.getUserById(1L)).thenReturn(new UserDto(1L, "johndoe", "john@learnhub.com", "John Doe", "STUDENT"));
        when(courseClient.getCourseById(2L)).thenReturn(new CourseDto(2L, "JAVA-101", "Java Basics", true));

        consumer.onPaymentCompleted(new PaymentCompletedEvent(9L, 1L, 2L, new BigDecimal("49.99")));

        verify(notificationService).record(eq(1L), eq("john@learnhub.com"), eq(NotificationType.PAYMENT_RECEIPT), contains("49.99"));
        verify(transactionalEmailService).sendPaymentReceipt("john@learnhub.com", new BigDecimal("49.99"), "Java Basics");
    }

    @Test
    void onPaymentCompleted_stillRecordsNotificationWhenUserServiceUnavailable() {
        when(userClient.getUserById(1L)).thenThrow(new RemoteServiceException("user-service unavailable"));

        consumer.onPaymentCompleted(new PaymentCompletedEvent(9L, 1L, 2L, new BigDecimal("49.99")));

        verify(notificationService).record(eq(1L), eq("1"), eq(NotificationType.PAYMENT_RECEIPT), contains("49.99"));
        verify(transactionalEmailService, never()).sendPaymentReceipt(eq("john@learnhub.com"), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void onPasswordResetRequested_sendsEmailWithResetLink() {
        consumer.onPasswordResetRequested(new PasswordResetRequestedEvent(1L, "john@learnhub.com", "John Doe", "abc-token"));

        verify(transactionalEmailService).sendPasswordReset("john@learnhub.com", "http://localhost:4200/reset-password?token=abc-token");
    }
}
