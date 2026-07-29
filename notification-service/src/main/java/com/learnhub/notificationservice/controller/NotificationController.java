package com.learnhub.notificationservice.controller;

import com.learnhub.notificationservice.dto.NotificationResponse;
import com.learnhub.notificationservice.service.NotificationService;
import com.learnhub.notificationservice.service.NotificationStreamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notification", description = "Notification history operations")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationStreamService notificationStreamService;

    @GetMapping
    @Operation(summary = "List notifications, optionally filtered by user")
    public ResponseEntity<List<NotificationResponse>> list(@RequestParam(required = false) Long userId) {
        return ResponseEntity.ok(userId == null
                ? notificationService.getAll()
                : notificationService.getByUser(userId));
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Stream live notifications for a user over server-sent events")
    public SseEmitter stream(@RequestParam Long userId) {
        return notificationStreamService.subscribe(userId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a notification by id")
    public ResponseEntity<NotificationResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.getById(id));
    }
}
