package com.learnhub.courseservice.repository;

import com.learnhub.courseservice.entity.Course;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class CourseSpecifications {

    private CourseSpecifications() {
    }

    public static Specification<Course> matching(String search, String category) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("title")), pattern),
                        builder.like(builder.lower(root.get("code")), pattern)));
            }
            if (StringUtils.hasText(category)) {
                predicates.add(builder.equal(root.get("category"), category.trim()));
            }
            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
