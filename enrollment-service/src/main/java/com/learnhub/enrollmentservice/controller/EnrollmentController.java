package com.learnhub.enrollmentservice.controller;

import com.learnhub.enrollmentservice.dto.EnrollmentRequest;
import com.learnhub.enrollmentservice.dto.EnrollmentResponse;
import com.learnhub.enrollmentservice.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/enrollments")
@RequiredArgsConstructor
@Tag(name = "Enrollment", description = "Course enrollment operations")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @PostMapping
    @Operation(summary = "Enroll a user into a course")
    public ResponseEntity<EnrollmentResponse> enroll(@Valid @RequestBody EnrollmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(enrollmentService.enroll(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an enrollment by id")
    public ResponseEntity<EnrollmentResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(enrollmentService.getById(id));
    }

    @GetMapping
    @Operation(summary = "List enrollments for a user")
    public ResponseEntity<List<EnrollmentResponse>> getByUser(@RequestParam Long userId) {
        return ResponseEntity.ok(enrollmentService.getByUser(userId));
    }

    @GetMapping("/{id}/lessons/completed")
    @Operation(summary = "List the completed lesson ids for an enrollment")
    public ResponseEntity<List<Long>> completedLessons(@PathVariable Long id) {
        return ResponseEntity.ok(enrollmentService.getCompletedLessons(id));
    }

    @PostMapping("/{id}/lessons/{lessonId}/complete")
    @Operation(summary = "Mark a lesson complete for an enrollment")
    public ResponseEntity<List<Long>> completeLesson(@PathVariable Long id, @PathVariable Long lessonId) {
        return ResponseEntity.ok(enrollmentService.markLessonComplete(id, lessonId));
    }

    @DeleteMapping("/{id}/lessons/{lessonId}/complete")
    @Operation(summary = "Mark a lesson incomplete for an enrollment")
    public ResponseEntity<List<Long>> uncompleteLesson(@PathVariable Long id, @PathVariable Long lessonId) {
        return ResponseEntity.ok(enrollmentService.markLessonIncomplete(id, lessonId));
    }
}
