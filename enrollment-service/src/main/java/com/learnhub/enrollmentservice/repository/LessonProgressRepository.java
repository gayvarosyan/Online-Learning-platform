package com.learnhub.enrollmentservice.repository;

import com.learnhub.enrollmentservice.entity.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {

    List<LessonProgress> findByEnrollmentId(Long enrollmentId);

    List<LessonProgress> findByEnrollmentIdIn(Collection<Long> enrollmentIds);

    boolean existsByEnrollmentIdAndLessonId(Long enrollmentId, Long lessonId);

    void deleteByEnrollmentIdAndLessonId(Long enrollmentId, Long lessonId);
}
