package com.learnhub.notificationservice.email;

import com.learnhub.notificationservice.config.SesProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.SendEmailRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SesEmailServiceTest {

    @Mock
    private SesClient sesClient;

    private SesEmailService emailService;

    @BeforeEach
    void setUp() {
        SesProperties properties = new SesProperties();
        properties.setRegion("us-east-1");
        properties.setFromAddress("no-reply@learnhub.example.com");
        emailService = new SesEmailService(sesClient, properties);
    }

    @Test
    void send_buildsRequestFromFromAddressAndMessage() {
        emailService.send(new EmailMessage("student@learnhub.com", "Welcome", "<p>Hi</p>"));

        ArgumentCaptor<SendEmailRequest> captor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(sesClient).sendEmail(captor.capture());

        SendEmailRequest request = captor.getValue();
        assertThat(request.source()).isEqualTo("no-reply@learnhub.example.com");
        assertThat(request.destination().toAddresses()).contains("student@learnhub.com");
        assertThat(request.message().subject().data()).isEqualTo("Welcome");
        assertThat(request.message().body().html().data()).isEqualTo("<p>Hi</p>");
    }

    @Test
    void send_swallowsFailureRatherThanPropagating() {
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
                .thenThrow(SdkClientException.create("no credentials"));

        assertThatCode(() -> emailService.send(new EmailMessage("student@learnhub.com", "Welcome", "<p>Hi</p>")))
                .doesNotThrowAnyException();
    }
}
