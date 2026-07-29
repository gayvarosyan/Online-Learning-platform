package com.learnhub.userservice.service;

import com.learnhub.userservice.dto.PageResponse;
import com.learnhub.userservice.dto.UserRequest;
import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.dto.UserUpdateRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface UserService {

    UserResponse register(UserRequest request);

    UserResponse createManagedUser(UserRequest request);

    UserResponse updateUser(Long id, UserUpdateRequest request);

    void deleteUser(Long id);

    UserResponse getById(Long id);

    List<UserResponse> getManageableUsers();

    UserResponse uploadProfilePicture(Long id, MultipartFile file);

    UserResponse deleteProfilePicture(Long id);

    PageResponse<UserResponse> searchCommunity(String search, Pageable pageable);

    UserResponse updateBio(Long id, String bio);
}
