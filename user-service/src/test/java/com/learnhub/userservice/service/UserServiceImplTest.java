package com.learnhub.userservice.service;

import com.learnhub.userservice.dto.PageResponse;
import com.learnhub.userservice.dto.UserRequest;
import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.entity.Role;
import com.learnhub.userservice.entity.User;
import com.learnhub.userservice.event.UserCreatedEvent;
import com.learnhub.userservice.event.UserEventPublisher;
import com.learnhub.userservice.exception.DuplicateResourceException;
import com.learnhub.userservice.exception.ResourceNotFoundException;
import com.learnhub.userservice.mapper.UserMapper;
import com.learnhub.userservice.repository.UserRepository;
import com.learnhub.userservice.service.impl.UserServiceImpl;
import com.learnhub.userservice.storage.StorageService;
import com.learnhub.userservice.validation.ImageFileValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private UserEventPublisher eventPublisher;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private StorageService storageService;

    @Mock
    private ImageFileValidator imageFileValidator;

    @Mock
    private UserResponseFactory userResponseFactory;

    @InjectMocks
    private UserServiceImpl userService;

    private UserRequest request;
    private User entity;
    private UserResponse response;

    @BeforeEach
    void setUp() {
        request = new UserRequest("johndoe", "john@learnhub.com", "John Doe", "secret123", Role.STUDENT);
        entity = User.builder()
                .id(1L)
                .username("johndoe")
                .email("john@learnhub.com")
                .fullName("John Doe")
                .password("hashed")
                .role(Role.STUDENT)
                .createdAt(Instant.now())
                .build();
        response = new UserResponse(1L, "johndoe", "john@learnhub.com", "John Doe", Role.STUDENT, entity.getCreatedAt(), null, null);
    }

    @Test
    void register_persistsUserAndPublishesEvent() {
        when(userRepository.existsByUsername("johndoe")).thenReturn(false);
        when(userRepository.existsByEmail("john@learnhub.com")).thenReturn(false);
        when(userMapper.toEntity(request)).thenReturn(entity);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(entity)).thenReturn(entity);
        when(userResponseFactory.create(entity)).thenReturn(response);

        UserResponse result = userService.register(request);

        assertThat(entity.getPassword()).isEqualTo("hashed");

        assertThat(result).isEqualTo(response);
        ArgumentCaptor<UserCreatedEvent> captor = ArgumentCaptor.forClass(UserCreatedEvent.class);
        verify(eventPublisher).publishUserCreated(captor.capture());
        assertThat(captor.getValue().userId()).isEqualTo(1L);
        assertThat(captor.getValue().email()).isEqualTo("john@learnhub.com");
    }

    @Test
    void register_downgradesRequestedAdminRoleToStudent() {
        UserRequest elevatedRequest = new UserRequest("johndoe", "john@learnhub.com", "John Doe", "secret123", Role.ADMIN);
        when(userRepository.existsByUsername("johndoe")).thenReturn(false);
        when(userRepository.existsByEmail("john@learnhub.com")).thenReturn(false);
        when(userMapper.toEntity(elevatedRequest)).thenReturn(entity);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(entity)).thenReturn(entity);
        when(userResponseFactory.create(entity)).thenReturn(response);

        userService.register(elevatedRequest);

        assertThat(entity.getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void register_honorsRequestedInstructorRole() {
        UserRequest instructorRequest = new UserRequest("johndoe", "john@learnhub.com", "John Doe", "secret123", Role.INSTRUCTOR);
        when(userRepository.existsByUsername("johndoe")).thenReturn(false);
        when(userRepository.existsByEmail("john@learnhub.com")).thenReturn(false);
        when(userMapper.toEntity(instructorRequest)).thenReturn(entity);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(entity)).thenReturn(entity);
        when(userResponseFactory.create(entity)).thenReturn(response);

        userService.register(instructorRequest);

        assertThat(entity.getRole()).isEqualTo(Role.INSTRUCTOR);
    }

    @Test
    void register_failsWhenUsernameExists() {
        when(userRepository.existsByUsername("johndoe")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Username already in use");

        verify(userRepository, never()).save(any());
        verify(eventPublisher, never()).publishUserCreated(any());
    }

    @Test
    void getById_returnsUserWhenFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(userResponseFactory.create(entity)).thenReturn(response);

        assertThat(userService.getById(1L)).isEqualTo(response);
    }

    @Test
    void getById_throwsWhenMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void uploadProfilePicture_replacesKeyAndDeletesOldImage() {
        entity.setProfilePictureKey("profile-pictures/1/old.png");
        MultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", "img-bytes".getBytes());

        when(userRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(storageService.upload(eq(file), eq("profile-pictures/1"))).thenReturn("profile-pictures/1/new.png");
        when(userRepository.save(entity)).thenReturn(entity);
        when(userResponseFactory.create(entity)).thenReturn(response);

        UserResponse result = userService.uploadProfilePicture(1L, file);

        assertThat(result).isEqualTo(response);
        assertThat(entity.getProfilePictureKey()).isEqualTo("profile-pictures/1/new.png");
        verify(imageFileValidator).validate(file);
        verify(storageService).delete("profile-pictures/1/old.png");
    }

    @Test
    void uploadProfilePicture_doesNotDeleteWhenNoPreviousImage() {
        MultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", "img-bytes".getBytes());

        when(userRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(storageService.upload(eq(file), eq("profile-pictures/1"))).thenReturn("profile-pictures/1/new.png");
        when(userRepository.save(entity)).thenReturn(entity);
        when(userResponseFactory.create(entity)).thenReturn(response);

        userService.uploadProfilePicture(1L, file);

        verify(storageService, never()).delete(anyString());
    }

    @Test
    void uploadProfilePicture_throwsWhenUserMissing() {
        MultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", "img-bytes".getBytes());
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.uploadProfilePicture(99L, file))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(storageService, never()).upload(any(), anyString());
    }

    @Test
    void deleteProfilePicture_removesKeyAndDeletesFromStorage() {
        entity.setProfilePictureKey("profile-pictures/1/old.png");
        when(userRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(userResponseFactory.create(entity)).thenReturn(response);

        UserResponse result = userService.deleteProfilePicture(1L);

        assertThat(result).isEqualTo(response);
        assertThat(entity.getProfilePictureKey()).isNull();
        verify(storageService).delete("profile-pictures/1/old.png");
        verify(userRepository).save(entity);
    }

    @Test
    void deleteProfilePicture_isNoOpWhenNoImageSet() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(userResponseFactory.create(entity)).thenReturn(response);

        userService.deleteProfilePicture(1L);

        verify(storageService, never()).delete(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void searchCommunity_returnsPagedResults() {
        Pageable pageable = PageRequest.of(0, 12);
        when(userRepository.findAll(ArgumentMatchers.<Specification<User>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(entity), pageable, 1));
        when(userResponseFactory.create(entity)).thenReturn(response);

        PageResponse<UserResponse> result = userService.searchCommunity("john", pageable);

        assertThat(result.content()).containsExactly(response);
        assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void updateBio_savesNewBioAndReturnsResponse() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(userRepository.save(entity)).thenReturn(entity);
        when(userResponseFactory.create(entity)).thenReturn(response);

        UserResponse result = userService.updateBio(1L, "Full-stack developer and lifelong learner.");

        assertThat(result).isEqualTo(response);
        assertThat(entity.getBio()).isEqualTo("Full-stack developer and lifelong learner.");
    }

    @Test
    void updateBio_throwsWhenUserMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateBio(99L, "hello"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
