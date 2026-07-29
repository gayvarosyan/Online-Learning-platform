package com.learnhub.courseservice.mapper;

import com.learnhub.courseservice.dto.LessonRequest;
import com.learnhub.courseservice.dto.LessonResponse;
import com.learnhub.courseservice.entity.Lesson;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface LessonMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "courseId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Lesson toEntity(LessonRequest request);

    LessonResponse toResponse(Lesson lesson);

    List<LessonResponse> toResponseList(List<Lesson> lessons);
}
