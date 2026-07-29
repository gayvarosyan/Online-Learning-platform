package com.learnhub.courseservice.service;

import com.learnhub.courseservice.dto.CourseRequest;
import com.learnhub.courseservice.dto.CourseResponse;
import com.learnhub.courseservice.dto.LessonMaterialResponse;
import com.learnhub.courseservice.dto.LessonRequest;
import com.learnhub.courseservice.dto.LessonResponse;
import com.learnhub.courseservice.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CourseService {

    CourseResponse create(CourseRequest request);

    CourseResponse update(Long id, CourseRequest request);

    void delete(Long id);

    CourseResponse getById(Long id);

    PageResponse<CourseResponse> list(String search, String category, Pageable pageable);

    List<String> getCategories();

    List<LessonResponse> getLessons(Long courseId);

    LessonResponse addLesson(Long courseId, LessonRequest request);

    List<LessonMaterialResponse> getMaterials(Long lessonId);

    LessonMaterialResponse uploadMaterial(Long lessonId, MultipartFile file);

    void deleteMaterial(Long materialId);
}
