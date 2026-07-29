package com.learnhub.userservice.dto;

import com.learnhub.userservice.entity.ResourceItemType;

import java.time.Instant;

public record ResourceItemResponse(
        Long id,
        Long ownerId,
        Long parentId,
        String name,
        ResourceItemType itemType,
        String contentType,
        Long sizeBytes,
        String downloadUrl,
        Instant createdAt,
        Instant updatedAt
) {
}
