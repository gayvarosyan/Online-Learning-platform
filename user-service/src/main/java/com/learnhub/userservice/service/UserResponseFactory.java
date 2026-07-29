package com.learnhub.userservice.service;

import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.entity.User;
import com.learnhub.userservice.mapper.UserMapper;
import com.learnhub.userservice.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserResponseFactory {

    private final UserMapper userMapper;
    private final StorageService storageService;

    public UserResponse create(User user) {
        UserResponse base = userMapper.toResponse(user);
        String pictureUrl = storageService.getUrl(user.getProfilePictureKey());
        return new UserResponse(base.id(), base.username(), base.email(), base.fullName(), base.role(),
                base.createdAt(), pictureUrl, base.bio());
    }
}
