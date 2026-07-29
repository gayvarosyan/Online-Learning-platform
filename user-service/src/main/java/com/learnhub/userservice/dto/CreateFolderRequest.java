package com.learnhub.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateFolderRequest(
        @NotNull(message = "Owner id is required")
        Long ownerId,

        Long parentId,

        @NotBlank(message = "Folder name is required")
        @Size(max = 150, message = "Folder name must be at most 150 characters")
        String name
) {
}
