package com.learnhub.courseservice.service;

import com.learnhub.courseservice.dto.LessonMaterialResponse;
import com.learnhub.courseservice.entity.LessonMaterial;
import com.learnhub.courseservice.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MaterialResponseFactory {

    private final StorageService storageService;

    public LessonMaterialResponse create(LessonMaterial material) {
        return new LessonMaterialResponse(material.getId(), material.getLessonId(), material.getFileName(),
                material.getContentType(), material.getSizeBytes(), storageService.getUrl(material.getStorageKey()),
                material.getUploadedAt());
    }
}
