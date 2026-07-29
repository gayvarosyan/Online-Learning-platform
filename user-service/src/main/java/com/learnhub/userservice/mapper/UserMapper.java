package com.learnhub.userservice.mapper;

import com.learnhub.userservice.dto.UserRequest;
import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.entity.User;
import org.mapstruct.Mapping;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "profilePictureKey", ignore = true)
    @Mapping(target = "bio", ignore = true)
    @Mapping(target = "role", ignore = true)
    User toEntity(UserRequest request);

    @Mapping(target = "profilePictureUrl", ignore = true)
    UserResponse toResponse(User user);
}
