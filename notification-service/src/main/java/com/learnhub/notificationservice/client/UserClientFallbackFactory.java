package com.learnhub.notificationservice.client;

import com.learnhub.notificationservice.exception.RemoteServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        log.error("user-service call failed, activating fallback", cause);
        return new UserClient() {
            @Override
            public UserDto getUserById(Long id) {
                throw new RemoteServiceException("User service is unavailable, cannot resolve user " + id);
            }

            @Override
            public List<UserDto> getManageableUsers() {
                throw new RemoteServiceException("User service is unavailable, cannot list users");
            }
        };
    }
}
