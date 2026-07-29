package com.learnhub.userservice.repository;

import com.learnhub.userservice.entity.Role;
import com.learnhub.userservice.entity.User;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class UserSpecifications {

    private UserSpecifications() {
    }

    public static Specification<User> communityMatching(String search) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(root.get("role").in(Role.STUDENT, Role.INSTRUCTOR));
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("fullName")), pattern),
                        builder.like(builder.lower(root.get("username")), pattern),
                        builder.like(builder.lower(root.get("bio")), pattern)));
            }
            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
