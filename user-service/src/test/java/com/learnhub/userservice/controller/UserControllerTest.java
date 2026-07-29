package com.learnhub.userservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.userservice.dto.PageResponse;
import com.learnhub.userservice.dto.UpdateBioRequest;
import com.learnhub.userservice.dto.UserRequest;
import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.entity.Role;
import com.learnhub.userservice.exception.ResourceNotFoundException;
import com.learnhub.userservice.security.SecurityConfig;
import com.learnhub.userservice.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @Test
    void register_returns201WithBody() throws Exception {
        UserRequest request = new UserRequest("johndoe", "john@learnhub.com", "John Doe", "secret123", Role.STUDENT);
        UserResponse response = new UserResponse(1L, "johndoe", "john@learnhub.com", "John Doe", Role.STUDENT, Instant.now(), null, null);
        when(userService.register(any())).thenReturn(response);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("johndoe"));
    }

    @Test
    void register_returns400OnInvalidPayload() throws Exception {
        UserRequest invalid = new UserRequest("", "not-an-email", "", "", null);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getById_returns404WhenMissing() throws Exception {
        when(userService.getById(eq(99L))).thenThrow(new ResourceNotFoundException("User not found with id: 99"));

        mockMvc.perform(get("/api/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void searchCommunity_returns200WithPagedBody() throws Exception {
        UserResponse response = new UserResponse(1L, "johndoe", "john@learnhub.com", "John Doe", Role.STUDENT, Instant.now(), null, "Learning Java.");
        PageResponse<UserResponse> page = new PageResponse<>(List.of(response), 0, 12, 1, 1);
        when(userService.searchCommunity(eq("john"), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/users/community").param("search", "john"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("johndoe"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void updateBio_returns200WithUpdatedResponse() throws Exception {
        UpdateBioRequest request = new UpdateBioRequest("Full-stack developer.");
        UserResponse response = new UserResponse(1L, "johndoe", "john@learnhub.com", "John Doe", Role.STUDENT, Instant.now(), null, "Full-stack developer.");
        when(userService.updateBio(eq(1L), eq("Full-stack developer."))).thenReturn(response);

        mockMvc.perform(patch("/api/users/1/bio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Full-stack developer."));
    }

    @Test
    void updateBio_returns400WhenTooLong() throws Exception {
        UpdateBioRequest request = new UpdateBioRequest("x".repeat(281));

        mockMvc.perform(patch("/api/users/1/bio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
