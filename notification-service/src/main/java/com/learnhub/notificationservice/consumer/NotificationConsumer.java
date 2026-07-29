package com.learnhub.notificationservice.consumer;

import com.learnhub.notificationservice.client.CourseClient;
import com.learnhub.notificationservice.client.CourseDto;
import com.learnhub.notificationservice.client.UserClient;
import com.learnhub.notificationservice.client.UserDto;
import com.learnhub.notificationservice.email.TransactionalEmailService;
import com.learnhub.notificationservice.entity.NotificationType;
import com.learnhub.notificationservice.event.ClassGroupInviteCreatedEvent;
import com.learnhub.notificationservice.event.EnrollmentCreatedEvent;
import com.learnhub.notificationservice.event.PasswordResetRequestedEvent;
import com.learnhub.notificationservice.event.PaymentCompletedEvent;
import com.learnhub.notificationservice.event.UserCreatedEvent;
import com.learnhub.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    private final NotificationService notificationService;
    private final TransactionalEmailService transactionalEmailService;
    private final UserClient userClient;
    private final CourseClient courseClient;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @KafkaListener(topics = "${app.kafka.topics.user-created}", groupId = "${spring.kafka.consumer.group-id}")
    public void onUserCreated(UserCreatedEvent event) {
        log.info("Received UserCreatedEvent for userId={}", event.userId());
        notificationService.record(event.userId(), event.email(), NotificationType.USER_WELCOME,
                "Welcome to LearnHub, " + event.fullName() + "!");
        trySendEmail(() -> transactionalEmailService.sendWelcomeEmail(event.email(), event.fullName()),
                "welcome email for userId=" + event.userId());
    }

    @KafkaListener(topics = "${app.kafka.topics.enrollment-created}", groupId = "${spring.kafka.consumer.group-id}")
    public void onEnrollmentCreated(EnrollmentCreatedEvent event) {
        log.info("Received EnrollmentCreatedEvent for enrollmentId={}", event.enrollmentId());
        notificationService.record(event.userId(), event.userEmail(), NotificationType.ENROLLMENT_CONFIRMATION,
                "You are now enrolled in " + event.courseTitle() + ".");
        trySendEmail(() -> transactionalEmailService.sendEnrollmentConfirmation(event.userEmail(), event.courseTitle()),
                "enrollment confirmation email for enrollmentId=" + event.enrollmentId());
    }

    @KafkaListener(topics = "${app.kafka.topics.payment-completed}", groupId = "${spring.kafka.consumer.group-id}")
    public void onPaymentCompleted(PaymentCompletedEvent event) {
        log.info("Received PaymentCompletedEvent for paymentId={}", event.paymentId());
        String recipientEmail = resolveUserEmail(event.userId());
        notificationService.record(event.userId(), recipientEmail, NotificationType.PAYMENT_RECEIPT,
                "We received your payment of " + event.amount() + " for course " + event.courseId() + ".");
        trySendEmail(() -> {
            CourseDto course = courseClient.getCourseById(event.courseId());
            transactionalEmailService.sendPaymentReceipt(recipientEmail, event.amount(), course.title());
        }, "payment receipt email for paymentId=" + event.paymentId());
    }

    @KafkaListener(topics = "${app.kafka.topics.class-group-invite-created}", groupId = "${spring.kafka.consumer.group-id}")
    public void onClassGroupInviteCreated(ClassGroupInviteCreatedEvent event) {
        log.info("Received ClassGroupInviteCreatedEvent for classGroupId={}", event.classGroupId());
        String recipientEmail = resolveUserEmail(event.studentId());
        String message = "You've been invited to join \"" + event.groupName() + "\" (" + event.courseTitle() + ").";
        notificationService.record(event.studentId(), recipientEmail, NotificationType.CLASS_GROUP_INVITE, message);
        trySendEmail(() -> transactionalEmailService.sendAnnouncement(recipientEmail, "You've been invited to a class group", message),
                "class group invite email for classGroupId=" + event.classGroupId());
    }

    @KafkaListener(topics = "${app.kafka.topics.password-reset-requested}", groupId = "${spring.kafka.consumer.group-id}")
    public void onPasswordResetRequested(PasswordResetRequestedEvent event) {
        log.info("Received PasswordResetRequestedEvent for userId={}", event.userId());
        String resetLink = frontendUrl + "/reset-password?token=" + event.resetToken();
        trySendEmail(() -> transactionalEmailService.sendPasswordReset(event.email(), resetLink),
                "password reset email for userId=" + event.userId());
    }

    private void trySendEmail(Runnable action, String description) {
        try {
            action.run();
        } catch (Exception e) {
            log.warn("Could not send {}: {}", description, e.getMessage());
        }
    }

    private String resolveUserEmail(Long userId) {
        try {
            UserDto user = userClient.getUserById(userId);
            return user != null ? user.email() : String.valueOf(userId);
        } catch (Exception e) {
            log.warn("Could not resolve email for userId={}: {}", userId, e.getMessage());
            return String.valueOf(userId);
        }
    }
}
