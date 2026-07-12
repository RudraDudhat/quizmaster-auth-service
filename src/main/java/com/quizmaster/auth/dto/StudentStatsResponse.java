package com.quizmaster.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** Mirror of analytics-service's StudentAnalyticsResponse (internal contract). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentStatsResponse {
    private long totalQuizzesTaken;
    private long totalQuizzesPassed;
    private BigDecimal averageScore;
    private BigDecimal bestScore;
    private BigDecimal passRate;
    private List<AttemptSummaryDto> recentAttempts;
}
