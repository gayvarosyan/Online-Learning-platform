package com.learnhub.courseservice.service;

import com.learnhub.courseservice.dto.CourseRequest;
import com.learnhub.courseservice.dto.CourseResponse;
import com.learnhub.courseservice.dto.LessonMaterialResponse;
import com.learnhub.courseservice.entity.Course;
import com.learnhub.courseservice.entity.LessonMaterial;
import com.learnhub.courseservice.exception.DuplicateResourceException;
import com.learnhub.courseservice.exception.ResourceNotFoundException;
import com.learnhub.courseservice.mapper.CourseMapper;
import com.learnhub.courseservice.repository.CourseRepository;
import com.learnhub.courseservice.repository.LessonMaterialRepository;
import com.learnhub.courseservice.service.impl.CourseServiceImpl;
import com.learnhub.courseservice.storage.StorageService;
import com.learnhub.courseservice.validation.MaterialFileValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceImplTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private com.learnhub.courseservice.repository.LessonRepository lessonRepository;

    @Mock
    private LessonMaterialRepository lessonMaterialRepository;

    @Mock
    private CourseMapper courseMapper;

    @Mock
    private com.learnhub.courseservice.mapper.LessonMapper lessonMapper;

    @Mock
    private StorageService storageService;

    @Mock
    private MaterialFileValidator materialFileValidator;

    @Mock
    private MaterialResponseFactory materialResponseFactory;

    @InjectMocks
    private CourseServiceImpl courseService;

    private CourseRequest request;
    private Course entity;
    private CourseResponse response;

    @BeforeEach
    void setUp() {
        request = new CourseRequest("JAVA-101", "Java Basics", "Intro to Java", "Jane Doe", "Programming", new BigDecimal("49.99"), true);
        entity = Course.builder()
                .id(1L)
                .code("JAVA-101")
                .title("Java Basics")
                .description("Intro to Java")
                .instructorName("Jane Doe")
                .category("Programming")
                .price(new BigDecimal("49.99"))
                .published(true)
                .createdAt(Instant.now())
                .build();
        response = new CourseResponse(1L, "JAVA-101", "Java Basics", "Intro to Java", "Jane Doe", "Programming",
                new BigDecimal("49.99"), true, entity.getCreatedAt());
    }

    @Test
    void create_persistsCourse() {
        when(courseRepository.existsByCode("JAVA-101")).thenReturn(false);
        when(courseMapper.toEntity(request)).thenReturn(entity);
        when(courseRepository.save(entity)).thenReturn(entity);
        when(courseMapper.toResponse(entity)).thenReturn(response);

        assertThat(courseService.create(request)).isEqualTo(response);
    }

    @Test
    void create_failsWhenCodeExists() {
        when(courseRepository.existsByCode("JAVA-101")).thenReturn(true);

        assertThatThrownBy(() -> courseService.create(request))
                .isInstanceOf(DuplicateResourceException.class);

        verify(courseRepository, never()).save(any());
    }

    @Test
    void update_throwsWhenCourseMissing() {
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.update(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void update_appliesChanges() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(courseRepository.save(entity)).thenReturn(entity);
        when(courseMapper.toResponse(entity)).thenReturn(response);

        assertThat(courseService.update(1L, request)).isEqualTo(response);
        verify(courseMapper).updateEntity(request, entity);
    }

    @Test
    void getMaterials_throwsWhenLessonMissing() {
        when(lessonRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> courseService.getMaterials(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getMaterials_returnsMappedList() {
        LessonMaterial material = LessonMaterial.builder().id(1L).lessonId(5L).fileName("slides.pdf").build();
        LessonMaterialResponse materialResponse = new LessonMaterialResponse(1L, 5L, "slides.pdf", "application/pdf", 100L, "https://signed-url", Instant.now());
        when(lessonRepository.existsById(5L)).thenReturn(true);
        when(lessonMaterialRepository.findByLessonIdOrderByUploadedAtAsc(5L)).thenReturn(List.of(material));
        when(materialResponseFactory.create(material)).thenReturn(materialResponse);

        assertThat(courseService.getMaterials(5L)).containsExactly(materialResponse);
    }

    @Test
    void uploadMaterial_validatesAndStoresUnderLessonPrefix() {
        MultipartFile file = new MockMultipartFile("file", "slides.pdf", "application/pdf", "pdf-bytes".getBytes());
        LessonMaterial saved = LessonMaterial.builder().id(1L).lessonId(5L).fileName("slides.pdf").storageKey("lesson-materials/5/abc.pdf").build();
        LessonMaterialResponse materialResponse = new LessonMaterialResponse(1L, 5L, "slides.pdf", "application/pdf", 9L, "https://signed-url", Instant.now());
        when(lessonRepository.existsById(5L)).thenReturn(true);
        when(storageService.upload(eq(file), eq("lesson-materials/5"))).thenReturn("lesson-materials/5/abc.pdf");
        when(lessonMaterialRepository.save(any(LessonMaterial.class))).thenReturn(saved);
        when(materialResponseFactory.create(saved)).thenReturn(materialResponse);

        assertThat(courseService.uploadMaterial(5L, file)).isEqualTo(materialResponse);
        verify(materialFileValidator).validate(file);
    }

    @Test
    void uploadMaterial_throwsWhenLessonMissing() {
        MultipartFile file = new MockMultipartFile("file", "slides.pdf", "application/pdf", "pdf-bytes".getBytes());
        when(lessonRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> courseService.uploadMaterial(99L, file))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(storageService, never()).upload(any(), any());
    }

    @Test
    void deleteMaterial_deletesFromStorageAndRepository() {
        LessonMaterial material = LessonMaterial.builder().id(1L).lessonId(5L).storageKey("lesson-materials/5/abc.pdf").build();
        when(lessonMaterialRepository.findById(1L)).thenReturn(Optional.of(material));

        courseService.deleteMaterial(1L);

        verify(storageService).delete("lesson-materials/5/abc.pdf");
        verify(lessonMaterialRepository).delete(material);
    }

    @Test
    void deleteMaterial_throwsWhenMissing() {
        when(lessonMaterialRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.deleteMaterial(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
