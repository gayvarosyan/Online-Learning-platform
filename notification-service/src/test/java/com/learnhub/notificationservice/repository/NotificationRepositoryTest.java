package com.learnhub.notificationservice.repository;

import com.learnhub.notificationservice.entity.Notification;
import com.learnhub.notificationservice.entity.NotificationType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class NotificationRepositoryTest {

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    void findByRecipient_returnsMatching() {
        notificationRepository.save(Notification.builder()
                .recipient("john@learnhub.com").type(NotificationType.USER_WELCOME).message("Welcome").build());

        assertThat(notificationRepository.findByRecipient("john@learnhub.com")).hasSize(1);
        assertThat(notificationRepository.findByRecipient("none@learnhub.com")).isEmpty();
    }
}
