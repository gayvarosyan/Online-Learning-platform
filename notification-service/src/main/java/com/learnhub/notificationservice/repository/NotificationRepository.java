package com.learnhub.notificationservice.repository;

import com.learnhub.notificationservice.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipient(String recipient);

    List<Notification> findByUserIdOrderByIdDesc(Long userId);
}
