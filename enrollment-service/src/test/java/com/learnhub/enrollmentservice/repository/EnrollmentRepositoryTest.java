package com.learnhub.enrollmentservice.repository;

import com.learnhub.enrollmentservice.entity.Enrollment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class EnrollmentRepositoryTest {

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Test
    void existsAndFindByUser_work() {
        enrollmentRepository.save(Enrollment.builder().userId(1L).courseId(2L).courseTitle("Java Basics").build());
        enrollmentRepository.save(Enrollment.builder().userId(1L).courseId(3L).courseTitle("Python Basics").build());

        assertThat(enrollmentRepository.existsByUserIdAndCourseId(1L, 2L)).isTrue();
        assertThat(enrollmentRepository.existsByUserIdAndCourseId(1L, 99L)).isFalse();
        assertThat(enrollmentRepository.findByUserId(1L)).hasSize(2);
    }
}
