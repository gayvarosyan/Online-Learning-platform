package com.learnhub.courseservice.repository;

import com.learnhub.courseservice.entity.LessonMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LessonMaterialRepository extends JpaRepository<LessonMaterial, Long> {

    List<LessonMaterial> findByLessonIdOrderByUploadedAtAsc(Long lessonId);
}
