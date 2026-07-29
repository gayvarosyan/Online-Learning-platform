package com.learnhub.userservice.service;

import com.learnhub.userservice.dto.ResourceItemResponse;
import com.learnhub.userservice.entity.InstructorFile;
import com.learnhub.userservice.entity.ResourceItemType;
import com.learnhub.userservice.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ResourceResponseFactory {

    private final StorageService storageService;

    public ResourceItemResponse create(InstructorFile item) {
        String url = item.getItemType() == ResourceItemType.FILE ? storageService.getUrl(item.getStorageKey()) : null;
        return new ResourceItemResponse(item.getId(), item.getOwnerId(), item.getParentId(), item.getName(),
                item.getItemType(), item.getContentType(), item.getSizeBytes(), url,
                item.getCreatedAt(), item.getUpdatedAt());
    }
}
