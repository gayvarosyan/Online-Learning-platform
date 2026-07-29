package com.learnhub.enrollmentservice.client;

import com.learnhub.enrollmentservice.exception.RemoteServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class CourseClientFallbackFactory implements FallbackFactory<CourseClient> {

    @Override
    public CourseClient create(Throwable cause) {
        log.error("course-service call failed, activating fallback", cause);
        return new CourseClient() {
            @Override
            public CourseDto getCourseById(Long id) {
                throw new RemoteServiceException("Course service is unavailable, cannot verify course " + id);
            }

            @Override
            public List<LessonDto> getLessons(Long courseId) {
                throw new RemoteServiceException("Course service is unavailable, cannot list lessons for course " + courseId);
            }

            @Override
            public List<LessonMaterialDto> getMaterials(Long lessonId) {
                throw new RemoteServiceException("Course service is unavailable, cannot list materials for lesson " + lessonId);
            }
        };
    }
}
