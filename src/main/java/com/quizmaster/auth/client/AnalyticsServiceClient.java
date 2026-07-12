package com.quizmaster.auth.client;

import com.quizmaster.auth.dto.StudentStatsResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Internal API of analytics-service, resolved via Eureka. Used only to embed a
 * student's performance stats in the admin detail view. analytics-service is a
 * leaf (it calls no one), so this edge introduces no dependency cycle.
 */
@FeignClient(name = "quizmaster-analytics-service", path = "/api/internal")
public interface AnalyticsServiceClient {

    @GetMapping("/students/{userId}/stats")
    StudentStatsResponse getStudentStats(@PathVariable("userId") Long userId);
}
