package com.learnhub.notificationservice.service;

import com.learnhub.notificationservice.dto.NotificationResponse;
import com.learnhub.notificationservice.entity.Notification;
import com.learnhub.notificationservice.entity.NotificationType;

import java.util.List;

public interface NotificationService {

    Notification record(Long userId, String recipient, NotificationType type, String message);

    List<NotificationResponse> getAll();

    List<NotificationResponse> getByUser(Long userId);

    NotificationResponse getById(Long id);
}
