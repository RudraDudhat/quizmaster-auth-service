package com.quizmaster.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/** Mirror of analytics-service's AttemptSummaryDto (internal contract). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttemptSummaryDto {
    private String attemptUuid;
    private String quizUuid;
    private String quizTitle;
    private Long studentUserId;
    private String studentEmail;
    private BigDecimal marksObtained;
    private BigDecimal totalMarksPossible;
    private BigDecimal percentage;
    private Boolean isPassed;
    private Instant gradedAt;
}
