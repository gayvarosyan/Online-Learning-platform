package com.learnhub.enrollmentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "course-service", dismiss404 = true, fallbackFactory = CourseClientFallbackFactory.class)
public interface CourseClient {

    @GetMapping("/api/courses/{id}")
    CourseDto getCourseById(@PathVariable("id") Long id);

    @GetMapping("/api/courses/{courseId}/lessons")
    List<LessonDto> getLessons(@PathVariable("courseId") Long courseId);

    @GetMapping("/api/courses/lessons/{lessonId}/materials")
    List<LessonMaterialDto> getMaterials(@PathVariable("lessonId") Long lessonId);
}
