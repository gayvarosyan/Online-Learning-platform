package com.learnhub.courseservice.controller;

import com.learnhub.courseservice.dto.ClassGroupMemberResponse;
import com.learnhub.courseservice.dto.ClassGroupRequest;
import com.learnhub.courseservice.dto.ClassGroupResponse;
import com.learnhub.courseservice.dto.InviteMemberRequest;
import com.learnhub.courseservice.dto.MyClassGroupResponse;
import com.learnhub.courseservice.dto.RespondInviteRequest;
import com.learnhub.courseservice.service.ClassGroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
@Tag(name = "ClassGroup", description = "Instructor class groups and student invites")
public class ClassGroupController {

    private final ClassGroupService classGroupService;

    @PostMapping("/{courseId}/class-groups")
    @Operation(summary = "Create a class group for a course")
    public ResponseEntity<ClassGroupResponse> create(@PathVariable Long courseId, @Valid @RequestBody ClassGroupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(classGroupService.create(courseId, request));
    }

    @GetMapping("/{courseId}/class-groups")
    @Operation(summary = "List a course's class groups")
    public ResponseEntity<List<ClassGroupResponse>> getByCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(classGroupService.getByCourse(courseId));
    }

    @GetMapping("/class-groups")
    @Operation(summary = "List class groups: an instructor's groups if instructorId is given, otherwise all groups")
    public ResponseEntity<List<ClassGroupResponse>> getByInstructor(@RequestParam(required = false) Long instructorId) {
        return ResponseEntity.ok(instructorId != null ? classGroupService.getByInstructor(instructorId) : classGroupService.getAll());
    }

    @GetMapping("/class-groups/mine")
    @Operation(summary = "List the class groups a student is invited to or active in")
    public ResponseEntity<List<MyClassGroupResponse>> getMine(@RequestParam Long userId) {
        return ResponseEntity.ok(classGroupService.getMine(userId));
    }

    @GetMapping("/class-groups/{groupId}")
    @Operation(summary = "Get a class group by id")
    public ResponseEntity<ClassGroupResponse> getById(@PathVariable Long groupId) {
        return ResponseEntity.ok(classGroupService.getById(groupId));
    }

    @PutMapping("/class-groups/{groupId}")
    @Operation(summary = "Update a class group's name/description")
    public ResponseEntity<ClassGroupResponse> update(@PathVariable Long groupId, @Valid @RequestBody ClassGroupRequest request) {
        return ResponseEntity.ok(classGroupService.update(groupId, request));
    }

    @DeleteMapping("/class-groups/{groupId}")
    @Operation(summary = "Delete a class group")
    public ResponseEntity<Void> delete(@PathVariable Long groupId) {
        classGroupService.delete(groupId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/class-groups/{groupId}/members")
    @Operation(summary = "Invite a student to a class group")
    public ResponseEntity<ClassGroupMemberResponse> invite(@PathVariable Long groupId, @Valid @RequestBody InviteMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(classGroupService.invite(groupId, request));
    }

    @GetMapping("/class-groups/{groupId}/members")
    @Operation(summary = "List a class group's members")
    public ResponseEntity<List<ClassGroupMemberResponse>> getMembers(@PathVariable Long groupId) {
        return ResponseEntity.ok(classGroupService.getMembers(groupId));
    }

    @PatchMapping("/class-groups/{groupId}/members/{userId}/respond")
    @Operation(summary = "Accept or decline a class group invite")
    public ResponseEntity<ClassGroupMemberResponse> respond(@PathVariable Long groupId, @PathVariable Long userId,
                                                              @Valid @RequestBody RespondInviteRequest request) {
        return ResponseEntity.ok(classGroupService.respond(groupId, userId, request));
    }

    @DeleteMapping("/class-groups/{groupId}/members/{userId}")
    @Operation(summary = "Remove a member from a class group")
    public ResponseEntity<Void> removeMember(@PathVariable Long groupId, @PathVariable Long userId) {
        classGroupService.removeMember(groupId, userId);
        return ResponseEntity.noContent().build();
    }
}
