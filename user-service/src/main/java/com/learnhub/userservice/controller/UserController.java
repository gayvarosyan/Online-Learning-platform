package com.learnhub.userservice.controller;

import com.learnhub.userservice.dto.PageResponse;
import com.learnhub.userservice.dto.UpdateBioRequest;
import com.learnhub.userservice.dto.UserRequest;
import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.dto.UserUpdateRequest;
import com.learnhub.userservice.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "User", description = "User registration and profile operations")
public class UserController {

    private final UserService userService;

    @PostMapping
    @Operation(summary = "Register a new user")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.register(request));
    }

    @PostMapping("/admin")
    @Operation(summary = "Create a user with an explicit role (used by the admin user management page)")
    public ResponseEntity<UserResponse> createManagedUser(@Valid @RequestBody UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createManagedUser(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a user by id")
    public ResponseEntity<UserResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a user's profile fields and role")
    public ResponseEntity<UserResponse> updateUser(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        return ResponseEntity.ok(userService.updateUser(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a user")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "List users excluding administrators")
    public ResponseEntity<List<UserResponse>> getManageableUsers() {
        return ResponseEntity.ok(userService.getManageableUsers());
    }

    @GetMapping("/community")
    @Operation(summary = "Search and page through students and instructors for the community directory")
    public ResponseEntity<PageResponse<UserResponse>> searchCommunity(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 12, sort = "fullName", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(userService.searchCommunity(search, pageable));
    }

    @PatchMapping("/{id}/bio")
    @Operation(summary = "Update the user's short bio")
    public ResponseEntity<UserResponse> updateBio(@PathVariable Long id, @Valid @RequestBody UpdateBioRequest request) {
        return ResponseEntity.ok(userService.updateBio(id, request.bio()));
    }

    @PostMapping(path = "/{id}/profile-picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload or replace the user's profile picture")
    public ResponseEntity<UserResponse> uploadProfilePicture(@PathVariable Long id,
                                                               @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(userService.uploadProfilePicture(id, file));
    }

    @DeleteMapping("/{id}/profile-picture")
    @Operation(summary = "Remove the user's profile picture")
    public ResponseEntity<UserResponse> deleteProfilePicture(@PathVariable Long id) {
        return ResponseEntity.ok(userService.deleteProfilePicture(id));
    }
}
