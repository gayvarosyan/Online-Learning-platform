package com.learnhub.userservice.validation;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class ImageFileValidator {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;

    private final FileValidationSupport support;

    public void validate(MultipartFile file) {
        support.validate(file, ALLOWED_CONTENT_TYPES, MAX_SIZE_BYTES, "5MB");
    }
}
