package com.learnhub.notificationservice.client;

import com.learnhub.notificationservice.exception.RemoteServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CourseClientFallbackFactory implements FallbackFactory<CourseClient> {

    @Override
    public CourseClient create(Throwable cause) {
        log.error("course-service call failed, activating fallback", cause);
        return id -> {
            throw new RemoteServiceException("Course service is unavailable, cannot resolve course " + id);
        };
    }
}
