package com.learnhub.courseservice.event;

public record ClassGroupInviteCreatedEvent(
        Long classGroupId,
        String groupName,
        String courseTitle,
        Long studentId
) {
}
