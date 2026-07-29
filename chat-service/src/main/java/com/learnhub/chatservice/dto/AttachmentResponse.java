package com.learnhub.chatservice.dto;

public record AttachmentResponse(
        String key,
        String fileName,
        String url
) {
}
