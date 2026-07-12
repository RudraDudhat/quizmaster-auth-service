package com.quizmaster.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Admin student detail: identity + group memberships (both auth-owned) plus
 * performance stats fetched from analytics-service. If analytics is
 * unreachable the stats degrade to zero/empty rather than failing the page.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AdminStudentDetailResponse {

    /** User UUID exposed to frontend — NOT Long id */
    private String uuid;
    private String fullName;
    private String email;
    private Boolean isActive;
    private Integer xpPoints;
    private Integer streakDays;
    private Instant createdAt;
    private Instant lastLoginAt;
    private String profilePictureUrl;
    private String bio;

    // ─── Performance stats (from analytics-service) ───
    private long totalQuizzesTaken;
    private long totalQuizzesPassed;
    private BigDecimal averageScore;
    private BigDecimal bestScore;
    private BigDecimal passRate;
    private List<AttemptSummaryDto> recentAttempts;

    // ─── Group memberships (auth-owned) ───
    private List<GroupResponse> groupMemberships;
}
