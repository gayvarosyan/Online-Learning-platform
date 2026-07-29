package com.learnhub.courseservice.service;

import com.learnhub.courseservice.dto.ClassGroupMemberResponse;
import com.learnhub.courseservice.dto.ClassGroupRequest;
import com.learnhub.courseservice.dto.ClassGroupResponse;
import com.learnhub.courseservice.dto.InviteMemberRequest;
import com.learnhub.courseservice.dto.MyClassGroupResponse;
import com.learnhub.courseservice.dto.RespondInviteRequest;

import java.util.List;

public interface ClassGroupService {

    ClassGroupResponse create(Long courseId, ClassGroupRequest request);

    ClassGroupResponse update(Long groupId, ClassGroupRequest request);

    void delete(Long groupId);

    ClassGroupResponse getById(Long groupId);

    List<ClassGroupResponse> getByCourse(Long courseId);

    List<ClassGroupResponse> getByInstructor(Long instructorId);

    List<ClassGroupResponse> getAll();

    ClassGroupMemberResponse invite(Long groupId, InviteMemberRequest request);

    List<ClassGroupMemberResponse> getMembers(Long groupId);

    void removeMember(Long groupId, Long userId);

    ClassGroupMemberResponse respond(Long groupId, Long userId, RespondInviteRequest request);

    List<MyClassGroupResponse> getMine(Long userId);
}
