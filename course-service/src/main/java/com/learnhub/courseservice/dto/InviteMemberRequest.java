package com.learnhub.courseservice.dto;

import jakarta.validation.constraints.NotNull;

public record InviteMemberRequest(

        @NotNull(message = "User id is required")
        Long userId
) {
}
