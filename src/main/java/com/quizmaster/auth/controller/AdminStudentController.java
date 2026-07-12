package com.quizmaster.auth.controller;

import com.quizmaster.auth.dto.AdminStudentDetailResponse;
import com.quizmaster.auth.dto.AdminStudentListResponse;
import com.quizmaster.auth.dto.ApiResponse;
import com.quizmaster.auth.dto.UpdateStudentStatusRequest;
import com.quizmaster.auth.service.AdminStudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Admin student management. Student identity + activation are auth-owned;
 * performance stats are pulled from analytics-service in the detail view.
 *
 * Reset-attempts is intentionally NOT here — it mutates attempt data and lives
 * on attempt-service (POST /api/v1/admin/attempts/reset).
 */
@RestController
@RequestMapping("/api/v1/admin/students")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@RequiredArgsConstructor
public class AdminStudentController {

    private final AdminStudentService adminStudentService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AdminStudentListResponse>>> getAllStudents(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) String keyword) {
        Page<AdminStudentListResponse> students = adminStudentService.getAllStudents(pageable, keyword);
        return ResponseEntity.ok(ApiResponse.success("Students retrieved", students));
    }

    @GetMapping("/{userUuid}")
    public ResponseEntity<ApiResponse<AdminStudentDetailResponse>> getStudentDetail(
            @PathVariable String userUuid) {
        return ResponseEntity.ok(ApiResponse.success("Student details retrieved",
                adminStudentService.getStudentDetail(userUuid)));
    }

    @PatchMapping("/{userUuid}/status")
    public ResponseEntity<ApiResponse<AdminStudentListResponse>> setStatus(
            @PathVariable String userUuid,
            @RequestBody @Valid UpdateStudentStatusRequest request) {
        AdminStudentListResponse updated = adminStudentService.setStudentStatus(userUuid, request);
        String msg = Boolean.FALSE.equals(request.getIsActive()) ? "Student suspended" : "Student reinstated";
        return ResponseEntity.ok(ApiResponse.success(msg, updated));
    }
}
