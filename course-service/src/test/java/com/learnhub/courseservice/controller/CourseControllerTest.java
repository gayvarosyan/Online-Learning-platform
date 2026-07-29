package com.learnhub.courseservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.courseservice.dto.CourseRequest;
import com.learnhub.courseservice.dto.CourseResponse;
import com.learnhub.courseservice.dto.LessonMaterialResponse;
import com.learnhub.courseservice.dto.LessonRequest;
import com.learnhub.courseservice.dto.LessonResponse;
import com.learnhub.courseservice.dto.PageResponse;
import com.learnhub.courseservice.exception.ResourceNotFoundException;
import com.learnhub.courseservice.service.CourseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CourseController.class)
class CourseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CourseService courseService;

    @Test
    void create_returns201() throws Exception {
        CourseRequest request = new CourseRequest("JAVA-101", "Java Basics", "Intro", "Jane", "Programming", new BigDecimal("49.99"), true);
        CourseResponse response = new CourseResponse(1L, "JAVA-101", "Java Basics", "Intro", "Jane", "Programming",
                new BigDecimal("49.99"), true, Instant.now());
        when(courseService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("JAVA-101"));
    }

    @Test
    void create_returns400OnInvalidPayload() throws Exception {
        CourseRequest invalid = new CourseRequest("", "", null, "", null, new BigDecimal("-1"), false);

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getById_returns404WhenMissing() throws Exception {
        when(courseService.getById(99L)).thenThrow(new ResourceNotFoundException("Course not found with id: 99"));

        mockMvc.perform(get("/api/courses/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void list_returnsPagedCourses() throws Exception {
        CourseResponse response = new CourseResponse(1L, "JAVA-101", "Java Basics", "Intro", "Jane", "Programming",
                new BigDecimal("49.99"), true, Instant.now());
        when(courseService.list(any(), any(), any()))
                .thenReturn(new PageResponse<>(List.of(response), 0, 9, 1, 1));

        mockMvc.perform(get("/api/courses?search=java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].code").value("JAVA-101"));
    }

    @Test
    void addLesson_returns201() throws Exception {
        LessonRequest request = new LessonRequest("Variables", "About variables", 1, 12);
        when(courseService.addLesson(eq(1L), any()))
                .thenReturn(new LessonResponse(5L, 1L, "Variables", "About variables", 1, 12));

        mockMvc.perform(post("/api/courses/1/lessons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Variables"));
    }

    @Test
    void uploadMaterial_returns201() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "slides.pdf", "application/pdf", "bytes".getBytes());
        when(courseService.uploadMaterial(eq(5L), any()))
                .thenReturn(new LessonMaterialResponse(1L, 5L, "slides.pdf", "application/pdf", 5L, "https://signed-url", Instant.now()));

        mockMvc.perform(multipart("/api/courses/lessons/5/materials").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.downloadUrl").value("https://signed-url"));
    }

    @Test
    void getMaterials_returns200() throws Exception {
        when(courseService.getMaterials(5L)).thenReturn(List.of(
                new LessonMaterialResponse(1L, 5L, "slides.pdf", "application/pdf", 5L, "https://signed-url", Instant.now())));

        mockMvc.perform(get("/api/courses/lessons/5/materials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fileName").value("slides.pdf"));
    }

    @Test
    void deleteMaterial_returns204() throws Exception {
        mockMvc.perform(delete("/api/courses/materials/1"))
                .andExpect(status().isNoContent());
    }
}
