package com.learnhub.userservice.validation;

import com.learnhub.userservice.exception.InvalidFileException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

@Component
public class FileValidationSupport {

    public void validate(MultipartFile file, Set<String> allowedContentTypes, long maxSizeBytes, String maxSizeLabel) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Please select a file to upload");
        }
        String contentType = file.getContentType();
        if (contentType == null || !allowedContentTypes.contains(contentType.toLowerCase())) {
            throw new InvalidFileException("Unsupported file type: " + contentType);
        }
        if (file.getSize() > maxSizeBytes) {
            throw new InvalidFileException("File exceeds the maximum size of " + maxSizeLabel);
        }
    }
}
