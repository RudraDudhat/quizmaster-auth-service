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

    /** 1 for the first attempt on a quiz, 2 for the second... Null on older rows. */
    private Integer attemptNumber;
    /** SUBMITTED or AUTO_SUBMITTED (time ran out). */
    private String status;
    /** Seconds between start and submit. Null on older rows. */
    private Long timeTakenSeconds;
    /** When the attempt was submitted (falls back to the grading time on older rows). */
    private Instant submittedAt;
    /** True while an essay answer is still waiting for manual grading. */
    private Boolean hasPendingReview;
}
