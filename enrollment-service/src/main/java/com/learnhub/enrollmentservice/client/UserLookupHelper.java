package com.learnhub.enrollmentservice.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserLookupHelper {

    private final UserClient userClient;

    public String resolveFullName(Long userId, String fallback) {
        try {
            UserDto user = userClient.getUserById(userId);
            return user == null ? fallback : user.fullName();
        } catch (Exception e) {
            return fallback;
        }
    }
}
