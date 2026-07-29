package com.learnhub.enrollmentservice.mapper;

import com.learnhub.enrollmentservice.dto.EnrollmentResponse;
import com.learnhub.enrollmentservice.entity.Enrollment;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class EnrollmentMapperTest {

    private final EnrollmentMapper mapper = Mappers.getMapper(EnrollmentMapper.class);

    @Test
    void toResponse_mapsAllFields() {
        Instant now = Instant.now();
        Enrollment enrollment = Enrollment.builder()
                .id(5L).userId(1L).courseId(2L).courseTitle("Java Basics").enrolledAt(now).build();

        EnrollmentResponse response = mapper.toResponse(enrollment);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.userId()).isEqualTo(1L);
        assertThat(response.courseId()).isEqualTo(2L);
        assertThat(response.courseTitle()).isEqualTo("Java Basics");
        assertThat(response.enrolledAt()).isEqualTo(now);
    }
}
