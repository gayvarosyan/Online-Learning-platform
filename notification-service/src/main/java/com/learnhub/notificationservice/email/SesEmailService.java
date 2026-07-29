package com.learnhub.notificationservice.email;

import com.learnhub.notificationservice.config.SesProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.Body;
import software.amazon.awssdk.services.ses.model.Content;
import software.amazon.awssdk.services.ses.model.Destination;
import software.amazon.awssdk.services.ses.model.Message;
import software.amazon.awssdk.services.ses.model.SendEmailRequest;

import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@RequiredArgsConstructor
public class SesEmailService implements EmailService {

    private static final String CHARSET = StandardCharsets.UTF_8.name();

    private final SesClient sesClient;
    private final SesProperties sesProperties;

    @Override
    public void send(EmailMessage message) {
        try {
            sesClient.sendEmail(SendEmailRequest.builder()
                    .source(sesProperties.getFromAddress())
                    .destination(Destination.builder().toAddresses(message.to()).build())
                    .message(Message.builder()
                            .subject(Content.builder().data(message.subject()).charset(CHARSET).build())
                            .body(Body.builder()
                                    .html(Content.builder().data(message.htmlBody()).charset(CHARSET).build())
                                    .build())
                            .build())
                    .build());
            log.info("Sent email to={} subject={}", message.to(), message.subject());
        } catch (Exception e) {
            log.warn("Failed to send email to={} subject={}: {}", message.to(), message.subject(), e.getMessage());
        }
    }
}
