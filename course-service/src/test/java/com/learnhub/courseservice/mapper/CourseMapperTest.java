package com.learnhub.courseservice.mapper;

import com.learnhub.courseservice.dto.CourseRequest;
import com.learnhub.courseservice.entity.Course;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class CourseMapperTest {

    private final CourseMapper mapper = Mappers.getMapper(CourseMapper.class);

    @Test
    void toEntity_mapsFields() {
        CourseRequest request = new CourseRequest("JAVA-101", "Java Basics", "Intro", "Jane", "Programming", new BigDecimal("10.00"), false);

        Course entity = mapper.toEntity(request);

        assertThat(entity.getId()).isNull();
        assertThat(entity.getCode()).isEqualTo("JAVA-101");
        assertThat(entity.getCategory()).isEqualTo("Programming");
        assertThat(entity.getPrice()).isEqualByComparingTo("10.00");
    }

    @Test
    void updateEntity_preservesIdAndCode() {
        Course existing = Course.builder().id(7L).code("JAVA-101").title("Old").price(new BigDecimal("5.00")).build();
        CourseRequest request = new CourseRequest("IGNORED", "New Title", "New", "Bob", "Design", new BigDecimal("20.00"), true);

        mapper.updateEntity(request, existing);

        assertThat(existing.getId()).isEqualTo(7L);
        assertThat(existing.getCode()).isEqualTo("JAVA-101");
        assertThat(existing.getTitle()).isEqualTo("New Title");
        assertThat(existing.isPublished()).isTrue();
    }
}
