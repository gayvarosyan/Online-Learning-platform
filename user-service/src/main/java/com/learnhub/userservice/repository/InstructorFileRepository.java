package com.learnhub.userservice.repository;

import com.learnhub.userservice.entity.InstructorFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface InstructorFileRepository extends JpaRepository<InstructorFile, Long>, JpaSpecificationExecutor<InstructorFile> {

    List<InstructorFile> findByParentId(Long parentId);
}
