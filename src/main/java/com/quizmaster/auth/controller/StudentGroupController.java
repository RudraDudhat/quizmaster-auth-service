package com.quizmaster.auth.controller;

import com.quizmaster.auth.dto.ApiResponse;
import com.quizmaster.auth.dto.GroupResponse;
import com.quizmaster.auth.service.StudentGroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The signed-in student's own group memberships. */
@RestController
@RequestMapping("/api/v1/student/groups")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentGroupController {

    private final StudentGroupService studentGroupService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<GroupResponse>>> getMyGroups(Authentication authentication) {
        String email = ((UserDetails) authentication.getPrincipal()).getUsername();
        return ResponseEntity.ok(ApiResponse.success("Groups retrieved",
                studentGroupService.getGroupsForStudent(email)));
    }
}
