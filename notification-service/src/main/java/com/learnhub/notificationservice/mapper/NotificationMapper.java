package com.learnhub.notificationservice.mapper;

import com.learnhub.notificationservice.dto.NotificationResponse;
import com.learnhub.notificationservice.entity.Notification;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    NotificationResponse toResponse(Notification notification);
}
