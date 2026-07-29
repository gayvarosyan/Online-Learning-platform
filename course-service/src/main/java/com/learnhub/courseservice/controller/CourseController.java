package com.learnhub.courseservice.controller;

import com.learnhub.courseservice.dto.CourseRequest;
import com.learnhub.courseservice.dto.CourseResponse;
import com.learnhub.courseservice.dto.LessonMaterialResponse;
import com.learnhub.courseservice.dto.LessonRequest;
import com.learnhub.courseservice.dto.LessonResponse;
import com.learnhub.courseservice.dto.PageResponse;
import com.learnhub.courseservice.service.CourseService;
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
@RequestMapping("/api/courses")
@RequiredArgsConstructor
@Tag(name = "Course", description = "Course catalog and lesson operations")
public class CourseController {

    private final CourseService courseService;

    @PostMapping
    @Operation(summary = "Create a new course")
    public ResponseEntity<CourseResponse> create(@Valid @RequestBody CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing course")
    public ResponseEntity<CourseResponse> update(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        return ResponseEntity.ok(courseService.update(id, request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a course by id")
    public ResponseEntity<CourseResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getById(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a course and its lessons, materials, and class groups")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        courseService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "Search and page through courses")
    public ResponseEntity<PageResponse<CourseResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @PageableDefault(size = 9, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(courseService.list(search, category, pageable));
    }

    @GetMapping("/categories")
    @Operation(summary = "List the distinct course categories")
    public ResponseEntity<List<String>> categories() {
        return ResponseEntity.ok(courseService.getCategories());
    }

    @GetMapping("/{courseId}/lessons")
    @Operation(summary = "List the lessons of a course")
    public ResponseEntity<List<LessonResponse>> lessons(@PathVariable Long courseId) {
        return ResponseEntity.ok(courseService.getLessons(courseId));
    }

    @PostMapping("/{courseId}/lessons")
    @Operation(summary = "Add a lesson to a course")
    public ResponseEntity<LessonResponse> addLesson(@PathVariable Long courseId, @Valid @RequestBody LessonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.addLesson(courseId, request));
    }

    @GetMapping("/lessons/{lessonId}/materials")
    @Operation(summary = "List a lesson's uploaded materials")
    public ResponseEntity<List<LessonMaterialResponse>> getMaterials(@PathVariable Long lessonId) {
        return ResponseEntity.ok(courseService.getMaterials(lessonId));
    }

    @PostMapping(path = "/lessons/{lessonId}/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a material file to a lesson")
    public ResponseEntity<LessonMaterialResponse> uploadMaterial(@PathVariable Long lessonId,
                                                                   @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.uploadMaterial(lessonId, file));
    }

    @DeleteMapping("/materials/{materialId}")
    @Operation(summary = "Delete a lesson material")
    public ResponseEntity<Void> deleteMaterial(@PathVariable Long materialId) {
        courseService.deleteMaterial(materialId);
        return ResponseEntity.noContent().build();
    }
}
