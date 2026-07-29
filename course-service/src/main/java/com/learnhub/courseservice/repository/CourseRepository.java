package com.learnhub.courseservice.repository;

import com.learnhub.courseservice.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    boolean existsByCode(String code);

    @Query("select distinct c.category from Course c where c.category is not null order by c.category")
    List<String> findDistinctCategories();
}
