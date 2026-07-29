package com.learnhub.notificationservice.event;

public record ClassGroupInviteCreatedEvent(
        Long classGroupId,
        String groupName,
        String courseTitle,
        Long studentId
) {
}
