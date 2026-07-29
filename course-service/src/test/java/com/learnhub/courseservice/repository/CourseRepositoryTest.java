package com.learnhub.courseservice.repository;

import com.learnhub.courseservice.entity.Course;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class CourseRepositoryTest {

    @Autowired
    private CourseRepository courseRepository;

    @Test
    void existsByCode_reflectsPersistedState() {
        courseRepository.save(Course.builder()
                .code("JAVA-101")
                .title("Java Basics")
                .instructorName("Jane")
                .price(new BigDecimal("49.99"))
                .published(true)
                .build());

        assertThat(courseRepository.existsByCode("JAVA-101")).isTrue();
        assertThat(courseRepository.existsByCode("PY-101")).isFalse();
    }
}
