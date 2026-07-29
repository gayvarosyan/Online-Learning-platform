package com.learnhub.courseservice.service.impl;

import com.learnhub.courseservice.dto.ClassGroupMemberResponse;
import com.learnhub.courseservice.dto.ClassGroupRequest;
import com.learnhub.courseservice.dto.ClassGroupResponse;
import com.learnhub.courseservice.dto.InviteMemberRequest;
import com.learnhub.courseservice.dto.MyClassGroupResponse;
import com.learnhub.courseservice.dto.RespondInviteRequest;
import com.learnhub.courseservice.entity.ClassGroup;
import com.learnhub.courseservice.entity.ClassGroupMember;
import com.learnhub.courseservice.entity.Course;
import com.learnhub.courseservice.entity.MembershipStatus;
import com.learnhub.courseservice.event.ClassGroupEventPublisher;
import com.learnhub.courseservice.event.ClassGroupInviteCreatedEvent;
import com.learnhub.courseservice.exception.DuplicateResourceException;
import com.learnhub.courseservice.exception.ResourceNotFoundException;
import com.learnhub.courseservice.repository.ClassGroupMemberRepository;
import com.learnhub.courseservice.repository.ClassGroupRepository;
import com.learnhub.courseservice.repository.CourseRepository;
import com.learnhub.courseservice.service.ClassGroupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClassGroupServiceImpl implements ClassGroupService {

    private final ClassGroupRepository classGroupRepository;
    private final ClassGroupMemberRepository memberRepository;
    private final CourseRepository courseRepository;
    private final ClassGroupEventPublisher eventPublisher;

    @Override
    @Transactional
    public ClassGroupResponse create(Long courseId, ClassGroupRequest request) {
        Course course = requireCourse(courseId);
        ClassGroup group = ClassGroup.builder()
                .courseId(courseId)
                .instructorId(request.instructorId())
                .name(request.name())
                .description(request.description())
                .build();
        ClassGroup saved = classGroupRepository.save(group);
        log.info("Created class group id={} for course={}", saved.getId(), courseId);
        return toResponse(saved, course.getTitle(), 0);
    }

    @Override
    @Transactional
    public ClassGroupResponse update(Long groupId, ClassGroupRequest request) {
        ClassGroup group = requireGroup(groupId);
        group.setName(request.name());
        group.setDescription(request.description());
        ClassGroup saved = classGroupRepository.save(group);
        Course course = requireCourse(saved.getCourseId());
        long memberCount = memberRepository.countByClassGroupIdAndStatus(groupId, MembershipStatus.ACTIVE);
        return toResponse(saved, course.getTitle(), memberCount);
    }

    @Override
    @Transactional
    public void delete(Long groupId) {
        requireGroup(groupId);
        memberRepository.findByClassGroupId(groupId).forEach(memberRepository::delete);
        classGroupRepository.deleteById(groupId);
        log.info("Deleted class group id={}", groupId);
    }

    @Override
    @Transactional(readOnly = true)
    public ClassGroupResponse getById(Long groupId) {
        ClassGroup group = requireGroup(groupId);
        Course course = requireCourse(group.getCourseId());
        long memberCount = memberRepository.countByClassGroupIdAndStatus(groupId, MembershipStatus.ACTIVE);
        return toResponse(group, course.getTitle(), memberCount);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassGroupResponse> getByCourse(Long courseId) {
        Course course = requireCourse(courseId);
        return classGroupRepository.findByCourseId(courseId).stream()
                .map(group -> toResponse(group, course.getTitle(),
                        memberRepository.countByClassGroupIdAndStatus(group.getId(), MembershipStatus.ACTIVE)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassGroupResponse> getByInstructor(Long instructorId) {
        List<ClassGroup> groups = classGroupRepository.findByInstructorIdOrderByCreatedAtDesc(instructorId);
        Map<Long, Course> coursesById = courseRepository.findAllById(groups.stream().map(ClassGroup::getCourseId).toList())
                .stream().collect(Collectors.toMap(Course::getId, Function.identity()));
        return groups.stream()
                .map(group -> toResponse(group,
                        coursesById.containsKey(group.getCourseId()) ? coursesById.get(group.getCourseId()).getTitle() : "",
                        memberRepository.countByClassGroupIdAndStatus(group.getId(), MembershipStatus.ACTIVE)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassGroupResponse> getAll() {
        List<ClassGroup> groups = classGroupRepository.findAllByOrderByCreatedAtDesc();
        Map<Long, Course> coursesById = courseRepository.findAllById(groups.stream().map(ClassGroup::getCourseId).toList())
                .stream().collect(Collectors.toMap(Course::getId, Function.identity()));
        return groups.stream()
                .map(group -> toResponse(group,
                        coursesById.containsKey(group.getCourseId()) ? coursesById.get(group.getCourseId()).getTitle() : "",
                        memberRepository.countByClassGroupIdAndStatus(group.getId(), MembershipStatus.ACTIVE)))
                .toList();
    }

    @Override
    @Transactional
    public ClassGroupMemberResponse invite(Long groupId, InviteMemberRequest request) {
        ClassGroup group = requireGroup(groupId);
        if (memberRepository.existsByClassGroupIdAndUserId(groupId, request.userId())) {
            throw new DuplicateResourceException("User " + request.userId() + " is already a member of this class group");
        }
        ClassGroupMember member = memberRepository.save(ClassGroupMember.builder()
                .classGroupId(groupId)
                .userId(request.userId())
                .status(MembershipStatus.INVITED)
                .build());
        log.info("Invited user={} to class group={}", request.userId(), groupId);

        Course course = requireCourse(group.getCourseId());
        eventPublisher.publishClassGroupInviteCreated(new ClassGroupInviteCreatedEvent(
                group.getId(), group.getName(), course.getTitle(), request.userId()));

        return toMemberResponse(member);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassGroupMemberResponse> getMembers(Long groupId) {
        requireGroup(groupId);
        return memberRepository.findByClassGroupId(groupId).stream().map(this::toMemberResponse).toList();
    }

    @Override
    @Transactional
    public void removeMember(Long groupId, Long userId) {
        ClassGroupMember member = memberRepository.findByClassGroupIdAndUserId(groupId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User " + userId + " is not a member of class group " + groupId));
        memberRepository.delete(member);
        log.info("Removed user={} from class group={}", userId, groupId);
    }

    @Override
    @Transactional
    public ClassGroupMemberResponse respond(Long groupId, Long userId, RespondInviteRequest request) {
        ClassGroupMember member = memberRepository.findByClassGroupIdAndUserId(groupId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User " + userId + " has no invite for class group " + groupId));
        member.setStatus(request.accept() ? MembershipStatus.ACTIVE : MembershipStatus.DECLINED);
        member.setRespondedAt(Instant.now());
        ClassGroupMember saved = memberRepository.save(member);
        log.info("User={} responded to class group={} invite: {}", userId, groupId, saved.getStatus());
        return toMemberResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MyClassGroupResponse> getMine(Long userId) {
        List<ClassGroupMember> memberships = memberRepository.findByUserId(userId);
        List<Long> groupIds = memberships.stream().map(ClassGroupMember::getClassGroupId).toList();
        Map<Long, ClassGroup> groupsById = classGroupRepository.findAllById(groupIds).stream()
                .collect(Collectors.toMap(ClassGroup::getId, Function.identity()));
        Map<Long, Course> coursesById = courseRepository.findAllById(
                groupsById.values().stream().map(ClassGroup::getCourseId).toList()
        ).stream().collect(Collectors.toMap(Course::getId, Function.identity()));

        return memberships.stream()
                .filter(member -> groupsById.containsKey(member.getClassGroupId()))
                .map(member -> {
                    ClassGroup group = groupsById.get(member.getClassGroupId());
                    Course course = coursesById.get(group.getCourseId());
                    return new MyClassGroupResponse(
                            group.getId(), group.getName(), group.getDescription(),
                            group.getCourseId(), course != null ? course.getTitle() : "",
                            member.getStatus(), member.getInvitedAt(), member.getRespondedAt());
                })
                .toList();
    }

    private Course requireCourse(Long courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + courseId));
    }

    private ClassGroup requireGroup(Long groupId) {
        return classGroupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Class group not found with id: " + groupId));
    }

    private ClassGroupResponse toResponse(ClassGroup group, String courseTitle, long memberCount) {
        return new ClassGroupResponse(group.getId(), group.getCourseId(), courseTitle, group.getInstructorId(),
                group.getName(), group.getDescription(), memberCount, group.getCreatedAt());
    }

    private ClassGroupMemberResponse toMemberResponse(ClassGroupMember member) {
        return new ClassGroupMemberResponse(member.getUserId(), member.getStatus(),
                member.getInvitedAt(), member.getRespondedAt());
    }
}
