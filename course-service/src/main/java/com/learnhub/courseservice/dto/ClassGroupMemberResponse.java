package com.learnhub.courseservice.dto;

import com.learnhub.courseservice.entity.MembershipStatus;

import java.time.Instant;

public record ClassGroupMemberResponse(
        Long userId,
        MembershipStatus status,
        Instant invitedAt,
        Instant respondedAt
) {
}
