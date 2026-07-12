package com.quizmaster.auth.controller;

import com.quizmaster.auth.dto.AddMembersRequest;
import com.quizmaster.auth.dto.AddMembersResponse;
import com.quizmaster.auth.dto.ApiResponse;
import com.quizmaster.auth.dto.CreateGroupRequest;
import com.quizmaster.auth.dto.GroupMemberResponse;
import com.quizmaster.auth.dto.GroupResponse;
import com.quizmaster.auth.dto.UpdateGroupRequest;
import com.quizmaster.auth.service.StudentGroupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin student-group management. auth-service authenticates the JWT itself
 * (see SecurityConfig), so the acting admin comes from the Authentication.
 */
@RestController
@RequestMapping("/api/v1/admin/groups")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@RequiredArgsConstructor
public class AdminStudentGroupController {

    private final StudentGroupService studentGroupService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<GroupResponse>>> getAllGroups(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<GroupResponse> groups = studentGroupService.getAllGroups(pageable);
        return ResponseEntity.ok(ApiResponse.success("Groups retrieved", groups));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<GroupResponse>> createGroup(
            @RequestBody @Valid CreateGroupRequest request,
            Authentication authentication) {
        GroupResponse group = studentGroupService.createGroup(request, extractEmail(authentication));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Group created", group));
    }

    @GetMapping("/{groupUuid}")
    public ResponseEntity<ApiResponse<GroupResponse>> getGroup(@PathVariable String groupUuid) {
        return ResponseEntity.ok(ApiResponse.success("Group retrieved",
                studentGroupService.getGroupByUuid(groupUuid)));
    }

    @PutMapping("/{groupUuid}")
    public ResponseEntity<ApiResponse<GroupResponse>> updateGroup(
            @PathVariable String groupUuid,
            @RequestBody @Valid UpdateGroupRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Group updated",
                studentGroupService.updateGroup(groupUuid, request)));
    }

    @DeleteMapping("/{groupUuid}")
    public ResponseEntity<ApiResponse<Void>> deleteGroup(@PathVariable String groupUuid) {
        studentGroupService.deleteGroup(groupUuid);
        return ResponseEntity.ok(ApiResponse.success("Group deleted"));
    }

    @PostMapping("/{groupUuid}/members")
    public ResponseEntity<ApiResponse<AddMembersResponse>> addMembers(
            @PathVariable String groupUuid,
            @RequestBody @Valid AddMembersRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Members processed",
                studentGroupService.addMembers(groupUuid, request)));
    }

    @DeleteMapping("/{groupUuid}/members/{userUuid}")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable String groupUuid,
            @PathVariable String userUuid) {
        studentGroupService.removeMember(groupUuid, userUuid);
        return ResponseEntity.ok(ApiResponse.success("Member removed"));
    }

    @GetMapping("/{groupUuid}/members")
    public ResponseEntity<ApiResponse<List<GroupMemberResponse>>> getGroupMembers(
            @PathVariable String groupUuid) {
        return ResponseEntity.ok(ApiResponse.success("Group members retrieved",
                studentGroupService.getGroupMembers(groupUuid)));
    }

    private String extractEmail(Authentication authentication) {
        return ((UserDetails) authentication.getPrincipal()).getUsername();
    }
}
