package com.learnhub.notificationservice.service.impl;

import com.learnhub.notificationservice.dto.NotificationResponse;
import com.learnhub.notificationservice.entity.Notification;
import com.learnhub.notificationservice.entity.NotificationType;
import com.learnhub.notificationservice.exception.ResourceNotFoundException;
import com.learnhub.notificationservice.mapper.NotificationMapper;
import com.learnhub.notificationservice.repository.NotificationRepository;
import com.learnhub.notificationservice.service.NotificationService;
import com.learnhub.notificationservice.service.NotificationStreamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final NotificationStreamService notificationStreamService;

    @Override
    @Transactional
    public Notification record(Long userId, String recipient, NotificationType type, String message) {
        Notification saved = notificationRepository.save(Notification.builder()
                .userId(userId)
                .recipient(recipient)
                .type(type)
                .message(message)
                .build());
        log.info("Recorded notification for {} [{}]: {}", recipient, type, message);
        notificationStreamService.publish(saved.getUserId(), notificationMapper.toResponse(saved));
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getAll() {
        return notificationRepository.findAll().stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getByUser(Long userId) {
        return notificationRepository.findByUserIdOrderByIdDesc(userId).stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationResponse getById(Long id) {
        return notificationRepository.findById(id)
                .map(notificationMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));
    }
}
