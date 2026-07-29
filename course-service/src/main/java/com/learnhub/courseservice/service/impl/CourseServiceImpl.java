package com.learnhub.courseservice.service.impl;

import com.learnhub.courseservice.dto.CourseRequest;
import com.learnhub.courseservice.dto.CourseResponse;
import com.learnhub.courseservice.dto.LessonMaterialResponse;
import com.learnhub.courseservice.dto.LessonRequest;
import com.learnhub.courseservice.dto.LessonResponse;
import com.learnhub.courseservice.dto.PageResponse;
import com.learnhub.courseservice.entity.ClassGroup;
import com.learnhub.courseservice.entity.Course;
import com.learnhub.courseservice.entity.Lesson;
import com.learnhub.courseservice.entity.LessonMaterial;
import com.learnhub.courseservice.exception.DuplicateResourceException;
import com.learnhub.courseservice.exception.ResourceNotFoundException;
import com.learnhub.courseservice.mapper.CourseMapper;
import com.learnhub.courseservice.mapper.LessonMapper;
import com.learnhub.courseservice.repository.ClassGroupMemberRepository;
import com.learnhub.courseservice.repository.ClassGroupRepository;
import com.learnhub.courseservice.repository.CourseRepository;
import com.learnhub.courseservice.repository.CourseSpecifications;
import com.learnhub.courseservice.repository.LessonMaterialRepository;
import com.learnhub.courseservice.repository.LessonRepository;
import com.learnhub.courseservice.service.CourseService;
import com.learnhub.courseservice.service.MaterialResponseFactory;
import com.learnhub.courseservice.storage.StorageService;
import com.learnhub.courseservice.validation.MaterialFileValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private static final String DEFAULT_CATEGORY = "General";
    private static final String MATERIAL_KEY_PREFIX = "lesson-materials";

    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final LessonMaterialRepository lessonMaterialRepository;
    private final ClassGroupRepository classGroupRepository;
    private final ClassGroupMemberRepository classGroupMemberRepository;
    private final CourseMapper courseMapper;
    private final LessonMapper lessonMapper;
    private final StorageService storageService;
    private final MaterialFileValidator materialFileValidator;
    private final MaterialResponseFactory materialResponseFactory;

    @Override
    @Transactional
    public CourseResponse create(CourseRequest request) {
        if (courseRepository.existsByCode(request.code())) {
            throw new DuplicateResourceException("Course code already in use: " + request.code());
        }
        Course course = courseMapper.toEntity(request);
        course.setCategory(normalizeCategory(request.category()));
        Course saved = courseRepository.save(course);
        log.info("Created course id={} code={}", saved.getId(), saved.getCode());
        return courseMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public CourseResponse update(Long id, CourseRequest request) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));
        courseMapper.updateEntity(request, course);
        course.setCategory(normalizeCategory(request.category()));
        Course updated = courseRepository.save(course);
        log.info("Updated course id={}", updated.getId());
        return courseMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        List<Lesson> lessons = lessonRepository.findByCourseIdOrderByOrderIndexAsc(id);
        for (Lesson lesson : lessons) {
            List<LessonMaterial> materials = lessonMaterialRepository.findByLessonIdOrderByUploadedAtAsc(lesson.getId());
            for (LessonMaterial material : materials) {
                storageService.delete(material.getStorageKey());
            }
            lessonMaterialRepository.deleteAll(materials);
        }
        lessonRepository.deleteAll(lessons);

        List<ClassGroup> classGroups = classGroupRepository.findByCourseId(id);
        List<Long> classGroupIds = classGroups.stream().map(ClassGroup::getId).toList();
        classGroupMemberRepository.deleteAll(classGroupMemberRepository.findByClassGroupIdIn(classGroupIds));
        classGroupRepository.deleteAll(classGroups);

        courseRepository.delete(course);
        log.info("Deleted course id={} code={}", id, course.getCode());
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponse getById(Long id) {
        return courseRepository.findById(id)
                .map(courseMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> list(String search, String category, Pageable pageable) {
        return PageResponse.from(courseRepository
                .findAll(CourseSpecifications.matching(search, category), pageable)
                .map(courseMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getCategories() {
        return courseRepository.findDistinctCategories();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LessonResponse> getLessons(Long courseId) {
        requireCourse(courseId);
        return lessonMapper.toResponseList(lessonRepository.findByCourseIdOrderByOrderIndexAsc(courseId));
    }

    @Override
    @Transactional
    public LessonResponse addLesson(Long courseId, LessonRequest request) {
        requireCourse(courseId);
        Lesson lesson = lessonMapper.toEntity(request);
        lesson.setCourseId(courseId);
        Lesson saved = lessonRepository.save(lesson);
        log.info("Added lesson id={} to course={}", saved.getId(), courseId);
        return lessonMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LessonMaterialResponse> getMaterials(Long lessonId) {
        requireLesson(lessonId);
        return lessonMaterialRepository.findByLessonIdOrderByUploadedAtAsc(lessonId).stream()
                .map(materialResponseFactory::create)
                .toList();
    }

    @Override
    @Transactional
    public LessonMaterialResponse uploadMaterial(Long lessonId, MultipartFile file) {
        materialFileValidator.validate(file);
        requireLesson(lessonId);

        String key = storageService.upload(file, MATERIAL_KEY_PREFIX + "/" + lessonId);
        LessonMaterial material = LessonMaterial.builder()
                .lessonId(lessonId)
                .fileName(file.getOriginalFilename())
                .storageKey(key)
                .contentType(file.getContentType())
                .sizeBytes(file.getSize())
                .build();
        LessonMaterial saved = lessonMaterialRepository.save(material);
        log.info("Uploaded material id={} for lesson={}", saved.getId(), lessonId);
        return materialResponseFactory.create(saved);
    }

    @Override
    @Transactional
    public void deleteMaterial(Long materialId) {
        LessonMaterial material = lessonMaterialRepository.findById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Material not found with id: " + materialId));
        storageService.delete(material.getStorageKey());
        lessonMaterialRepository.delete(material);
        log.info("Deleted material id={}", materialId);
    }

    private void requireCourse(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new ResourceNotFoundException("Course not found with id: " + courseId);
        }
    }

    private void requireLesson(Long lessonId) {
        if (!lessonRepository.existsById(lessonId)) {
            throw new ResourceNotFoundException("Lesson not found with id: " + lessonId);
        }
    }

    private String normalizeCategory(String category) {
        return StringUtils.hasText(category) ? category.trim() : DEFAULT_CATEGORY;
    }
}
