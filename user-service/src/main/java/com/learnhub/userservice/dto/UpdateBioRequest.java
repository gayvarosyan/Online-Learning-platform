package com.learnhub.userservice.dto;

import jakarta.validation.constraints.Size;

public record UpdateBioRequest(
        @Size(max = 280, message = "Bio must be at most 280 characters")
        String bio
) {
}
