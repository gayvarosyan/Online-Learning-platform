package com.learnhub.courseservice.repository;

import com.learnhub.courseservice.entity.ClassGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClassGroupRepository extends JpaRepository<ClassGroup, Long> {

    List<ClassGroup> findByCourseId(Long courseId);

    List<ClassGroup> findByInstructorIdOrderByCreatedAtDesc(Long instructorId);

    List<ClassGroup> findAllByOrderByCreatedAtDesc();
}
