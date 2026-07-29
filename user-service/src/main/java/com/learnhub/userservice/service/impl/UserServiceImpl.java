package com.learnhub.userservice.service.impl;

import com.learnhub.userservice.dto.PageResponse;
import com.learnhub.userservice.dto.UserRequest;
import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.dto.UserUpdateRequest;
import com.learnhub.userservice.entity.Role;
import com.learnhub.userservice.entity.User;
import com.learnhub.userservice.event.UserCreatedEvent;
import com.learnhub.userservice.event.UserEventPublisher;
import com.learnhub.userservice.exception.DuplicateResourceException;
import com.learnhub.userservice.exception.ResourceNotFoundException;
import com.learnhub.userservice.mapper.UserMapper;
import com.learnhub.userservice.repository.UserRepository;
import com.learnhub.userservice.repository.UserSpecifications;
import com.learnhub.userservice.service.UserResponseFactory;
import com.learnhub.userservice.service.UserService;
import com.learnhub.userservice.storage.StorageService;
import com.learnhub.userservice.validation.ImageFileValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String PROFILE_PICTURE_KEY_PREFIX = "profile-pictures";

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final UserEventPublisher eventPublisher;
    private final PasswordEncoder passwordEncoder;
    private final StorageService storageService;
    private final ImageFileValidator imageFileValidator;
    private final UserResponseFactory userResponseFactory;

    @Override
    @Transactional
    public UserResponse register(UserRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Username already in use: " + request.username());
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email already in use: " + request.email());
        }

        User entity = userMapper.toEntity(request);
        entity.setPassword(passwordEncoder.encode(request.password()));

        entity.setRole(request.role() == Role.ADMIN ? Role.STUDENT : request.role());
        User saved = userRepository.save(entity);
        log.info("Registered user id={} username={} role={}", saved.getId(), saved.getUsername(), saved.getRole());

        eventPublisher.publishUserCreated(
                new UserCreatedEvent(saved.getId(), saved.getUsername(), saved.getEmail(), saved.getFullName()));

        return userResponseFactory.create(saved);
    }

    @Override
    @Transactional
    public UserResponse createManagedUser(UserRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Username already in use: " + request.username());
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email already in use: " + request.email());
        }

        User entity = userMapper.toEntity(request);
        entity.setPassword(passwordEncoder.encode(request.password()));
        entity.setRole(request.role());
        User saved = userRepository.save(entity);
        log.info("Admin-created user id={} username={} role={}", saved.getId(), saved.getUsername(), saved.getRole());

        eventPublisher.publishUserCreated(
                new UserCreatedEvent(saved.getId(), saved.getUsername(), saved.getEmail(), saved.getFullName()));

        return userResponseFactory.create(saved);
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request) {
        User user = findUserOrThrow(id);
        if (userRepository.existsByUsernameAndIdNot(request.username(), id)) {
            throw new DuplicateResourceException("Username already in use: " + request.username());
        }
        if (userRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new DuplicateResourceException("Email already in use: " + request.email());
        }

        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setRole(request.role());
        User saved = userRepository.save(user);
        log.info("Updated user id={} username={} role={}", saved.getId(), saved.getUsername(), saved.getRole());

        return userResponseFactory.create(saved);
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        User user = findUserOrThrow(id);
        userRepository.delete(user);
        log.info("Deleted user id={} username={}", id, user.getUsername());
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return userResponseFactory.create(findUserOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getManageableUsers() {
        return userRepository.findByRoleNot(Role.ADMIN).stream()
                .map(userResponseFactory::create)
                .toList();
    }

    @Override
    @Transactional
    public UserResponse uploadProfilePicture(Long id, MultipartFile file) {
        imageFileValidator.validate(file);
        User user = findUserOrThrow(id);
        String oldKey = user.getProfilePictureKey();

        String newKey = storageService.upload(file, PROFILE_PICTURE_KEY_PREFIX + "/" + id);
        user.setProfilePictureKey(newKey);
        User saved = userRepository.save(user);

        if (oldKey != null) {
            storageService.delete(oldKey);
        }
        log.info("Updated profile picture for user id={}", id);

        return userResponseFactory.create(saved);
    }

    @Override
    @Transactional
    public UserResponse deleteProfilePicture(Long id) {
        User user = findUserOrThrow(id);
        String key = user.getProfilePictureKey();
        if (key != null) {
            storageService.delete(key);
            user.setProfilePictureKey(null);
            userRepository.save(user);
            log.info("Removed profile picture for user id={}", id);
        }
        return userResponseFactory.create(user);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> searchCommunity(String search, Pageable pageable) {
        Page<UserResponse> page = userRepository.findAll(UserSpecifications.communityMatching(search), pageable)
                .map(userResponseFactory::create);
        return PageResponse.from(page);
    }

    @Override
    @Transactional
    public UserResponse updateBio(Long id, String bio) {
        User user = findUserOrThrow(id);
        user.setBio(bio);
        User saved = userRepository.save(user);
        log.info("Updated bio for user id={}", id);
        return userResponseFactory.create(saved);
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
}
