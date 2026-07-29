package com.learnhub.courseservice.repository;

import com.learnhub.courseservice.entity.ClassGroupMember;
import com.learnhub.courseservice.entity.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClassGroupMemberRepository extends JpaRepository<ClassGroupMember, Long> {

    List<ClassGroupMember> findByClassGroupId(Long classGroupId);

    List<ClassGroupMember> findByClassGroupIdIn(List<Long> classGroupIds);

    List<ClassGroupMember> findByUserId(Long userId);

    Optional<ClassGroupMember> findByClassGroupIdAndUserId(Long classGroupId, Long userId);

    boolean existsByClassGroupIdAndUserId(Long classGroupId, Long userId);

    long countByClassGroupIdAndStatus(Long classGroupId, MembershipStatus status);
}
