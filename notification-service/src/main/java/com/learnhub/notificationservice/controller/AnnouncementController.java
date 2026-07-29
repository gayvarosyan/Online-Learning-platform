package com.learnhub.notificationservice.controller;

import com.learnhub.notificationservice.dto.AnnouncementRequest;
import com.learnhub.notificationservice.service.AnnouncementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications/announcements")
@RequiredArgsConstructor
@Tag(name = "Announcement", description = "Admin broadcast announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    @PostMapping
    @Operation(summary = "Broadcast an announcement (in-app + email) to a set of users")
    public ResponseEntity<Map<String, Integer>> broadcast(@Valid @RequestBody AnnouncementRequest request) {
        int recipientCount = announcementService.broadcast(request);
        return ResponseEntity.ok(Map.of("recipientCount", recipientCount));
    }
}
