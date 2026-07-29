package com.learnhub.notificationservice.service;

import com.learnhub.notificationservice.dto.AnnouncementRequest;

public interface AnnouncementService {

    int broadcast(AnnouncementRequest request);
}
