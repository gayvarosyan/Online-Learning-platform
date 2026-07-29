package com.learnhub.enrollmentservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.enrollmentservice.dto.EnrollmentRequest;
import com.learnhub.enrollmentservice.dto.EnrollmentResponse;
import com.learnhub.enrollmentservice.exception.GlobalExceptionHandler;
import com.learnhub.enrollmentservice.exception.ResourceNotFoundException;
import com.learnhub.enrollmentservice.service.EnrollmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EnrollmentControllerTest {

    private final EnrollmentService enrollmentService = Mockito.mock(EnrollmentService.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new EnrollmentController(enrollmentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void enroll_returns201() throws Exception {
        EnrollmentRequest request = new EnrollmentRequest(1L, 2L);
        when(enrollmentService.enroll(any())).thenReturn(
                new EnrollmentResponse(5L, 1L, 2L, "Java Basics", Instant.now()));

        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseTitle").value("Java Basics"));
    }

    @Test
    void enroll_returns400OnInvalidPayload() throws Exception {
        EnrollmentRequest invalid = new EnrollmentRequest(null, null);

        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getById_returns404WhenMissing() throws Exception {
        when(enrollmentService.getById(99L)).thenThrow(new ResourceNotFoundException("Enrollment not found with id: 99"));

        mockMvc.perform(get("/api/enrollments/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
