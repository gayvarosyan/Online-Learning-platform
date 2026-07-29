package com.learnhub.userservice.repository;

import com.learnhub.userservice.entity.InstructorFile;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class InstructorFileSpecifications {

    private InstructorFileSpecifications() {
    }

    public static Specification<InstructorFile> matching(Long ownerId, Long parentId, String search) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("ownerId"), ownerId));
            if (StringUtils.hasText(search)) {
                predicates.add(builder.like(builder.lower(root.get("name")), "%" + search.trim().toLowerCase() + "%"));
            } else if (parentId == null) {
                predicates.add(builder.isNull(root.get("parentId")));
            } else {
                predicates.add(builder.equal(root.get("parentId"), parentId));
            }
            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
