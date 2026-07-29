package com.learnhub.notificationservice.email;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TransactionalEmailService {

    private final EmailService emailService;
    private final EmailTemplateRenderer templateRenderer;

    public void sendWelcomeEmail(String to, String fullName) {
        String html = templateRenderer.render("welcome", Map.of("fullName", fullName));
        emailService.send(new EmailMessage(to, "Welcome to LearnHub!", html));
    }

    public void sendEnrollmentConfirmation(String to, String courseTitle) {
        String html = templateRenderer.render("enrollment-confirmation", Map.of("courseTitle", courseTitle));
        emailService.send(new EmailMessage(to, "You're enrolled in " + courseTitle, html));
    }

    public void sendPaymentReceipt(String to, BigDecimal amount, String courseTitle) {
        String html = templateRenderer.render("payment-receipt", Map.of(
                "amount", amount.setScale(2, java.math.RoundingMode.HALF_UP).toString(),
                "courseTitle", courseTitle));
        emailService.send(new EmailMessage(to, "Payment Receipt - LearnHub", html));
    }

    public void sendPasswordReset(String to, String resetLink) {
        String html = templateRenderer.render("password-reset", Map.of("resetLink", resetLink));
        emailService.send(new EmailMessage(to, "Reset your LearnHub password", html));
    }

    public void sendAnnouncement(String to, String subject, String content) {
        String html = templateRenderer.render("announcement", Map.of("subject", subject, "content", content));
        emailService.send(new EmailMessage(to, subject, html));
    }
}
