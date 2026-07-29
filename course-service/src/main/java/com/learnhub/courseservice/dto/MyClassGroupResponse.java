package com.learnhub.courseservice.dto;

import com.learnhub.courseservice.entity.MembershipStatus;

import java.time.Instant;

public record MyClassGroupResponse(
        Long classGroupId,
        String name,
        String description,
        Long courseId,
        String courseTitle,
        MembershipStatus status,
        Instant invitedAt,
        Instant respondedAt
) {
}
