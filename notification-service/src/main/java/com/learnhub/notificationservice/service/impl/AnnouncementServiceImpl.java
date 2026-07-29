package com.learnhub.notificationservice.service.impl;

import com.learnhub.notificationservice.client.UserClient;
import com.learnhub.notificationservice.client.UserDto;
import com.learnhub.notificationservice.dto.AnnouncementRequest;
import com.learnhub.notificationservice.email.TransactionalEmailService;
import com.learnhub.notificationservice.entity.NotificationType;
import com.learnhub.notificationservice.service.AnnouncementService;
import com.learnhub.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnnouncementServiceImpl implements AnnouncementService {

    private static final String ALL_AUDIENCE = "ALL";

    private final UserClient userClient;
    private final NotificationService notificationService;
    private final TransactionalEmailService transactionalEmailService;

    @Override
    public int broadcast(AnnouncementRequest request) {
        String audience = StringUtils.hasText(request.audience()) ? request.audience() : ALL_AUDIENCE;
        List<UserDto> recipients = userClient.getManageableUsers().stream()
                .filter(user -> ALL_AUDIENCE.equals(audience) || audience.equals(user.role()))
                .toList();

        recipients.forEach(user -> sendToRecipient(user, request));
        log.info("Broadcast announcement '{}' to {} recipient(s) (audience={})", request.subject(), recipients.size(), audience);
        return recipients.size();
    }

    private void sendToRecipient(UserDto user, AnnouncementRequest request) {
        try {
            notificationService.record(user.id(), user.email(), NotificationType.ANNOUNCEMENT, request.subject());
            transactionalEmailService.sendAnnouncement(user.email(), request.subject(), request.message());
        } catch (Exception e) {
            log.warn("Could not deliver announcement to userId={}: {}", user.id(), e.getMessage());
        }
    }
}
