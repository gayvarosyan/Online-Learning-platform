package com.learnhub.notificationservice.email;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionalEmailServiceTest {

    @Mock
    private EmailService emailService;

    @Mock
    private EmailTemplateRenderer templateRenderer;

    @InjectMocks
    private TransactionalEmailService transactionalEmailService;

    @Test
    void sendWelcomeEmail_rendersWelcomeTemplateAndSends() {
        when(templateRenderer.render(eq("welcome"), any())).thenReturn("<p>Welcome Jane</p>");

        transactionalEmailService.sendWelcomeEmail("jane@learnhub.com", "Jane Doe");

        ArgumentCaptor<EmailMessage> captor = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailService).send(captor.capture());
        assertThat(captor.getValue().to()).isEqualTo("jane@learnhub.com");
        assertThat(captor.getValue().htmlBody()).isEqualTo("<p>Welcome Jane</p>");
    }

    @Test
    void sendPaymentReceipt_formatsAmountToTwoDecimals() {
        when(templateRenderer.render(eq("payment-receipt"), any())).thenReturn("<p>Receipt</p>");

        transactionalEmailService.sendPaymentReceipt("jane@learnhub.com", new BigDecimal("49.9"), "Java Basics");

        ArgumentCaptor<java.util.Map<String, String>> variablesCaptor = ArgumentCaptor.forClass(java.util.Map.class);
        verify(templateRenderer).render(eq("payment-receipt"), variablesCaptor.capture());
        assertThat(variablesCaptor.getValue()).containsEntry("amount", "49.90");
        assertThat(variablesCaptor.getValue()).containsEntry("courseTitle", "Java Basics");
    }

    @Test
    void sendPasswordReset_passesResetLinkToTemplate() {
        when(templateRenderer.render(eq("password-reset"), any())).thenReturn("<p>Reset</p>");

        transactionalEmailService.sendPasswordReset("jane@learnhub.com", "https://app/reset?token=abc");

        verify(templateRenderer).render("password-reset", java.util.Map.of("resetLink", "https://app/reset?token=abc"));
    }
}
