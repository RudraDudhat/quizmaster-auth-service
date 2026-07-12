package com.quizmaster.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Row in the admin student list. Identity only — per-student performance stats
 * are NOT fetched here (that would be a cross-service call per row); they live
 * on the detail view instead.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AdminStudentListResponse {

    /** User UUID exposed to frontend — NOT Long id */
    private String uuid;
    private String fullName;
    private String email;
    private Boolean isActive;
    private Integer xpPoints;
    private Integer streakDays;
    private Instant createdAt;
    private Instant lastLoginAt;
}
