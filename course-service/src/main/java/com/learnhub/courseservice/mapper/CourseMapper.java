package com.learnhub.courseservice.mapper;

import com.learnhub.courseservice.dto.CourseRequest;
import com.learnhub.courseservice.dto.CourseResponse;
import com.learnhub.courseservice.entity.Course;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CourseMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Course toEntity(CourseRequest request);

    CourseResponse toResponse(Course course);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    void updateEntity(CourseRequest request, @MappingTarget Course course);
}
