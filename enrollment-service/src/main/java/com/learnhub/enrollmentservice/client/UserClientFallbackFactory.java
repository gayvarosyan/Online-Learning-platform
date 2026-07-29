package com.learnhub.enrollmentservice.client;

import com.learnhub.enrollmentservice.exception.RemoteServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        log.error("user-service call failed, activating fallback", cause);
        return id -> {
            throw new RemoteServiceException("User service is unavailable, cannot verify user " + id);
        };
    }
}
