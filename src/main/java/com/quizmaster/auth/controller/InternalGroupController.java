package com.quizmaster.auth.controller;

import com.quizmaster.auth.dto.GroupSummaryResponse;
import com.quizmaster.auth.repository.StudentGroupMemberRepository;
import com.quizmaster.auth.repository.UserRepository;
import com.quizmaster.auth.repository.StudentGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * INTERNAL service-to-service API.
 *
 * These endpoints are consumed by other microservices (quiz-service, and
 * later attempt/notification-service) over the internal network via
 * Eureka + Feign. They are NOT routed by the api-gateway, so they are
 * unreachable from the public internet — in docker-compose only the
 * gateway's port is published.
 *
 * Convention: everything under /api/internal/** is trusted-network-only.
 * Never add a gateway route for these paths.
 */
@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalGroupController {

    private final StudentGroupMemberRepository studentGroupMemberRepository;
    private final StudentGroupRepository studentGroupRepository;
    private final UserRepository userRepository;

    /** Public profile of a user, for showing names next to results (leaderboard). */
    public record UserSummary(Long id, String uuid, String fullName, String displayName, String profilePictureUrl) {}

    /** Batch name lookup by user id — used by attempt-service for leaderboards. */
    @GetMapping("/users")
    public ResponseEntity<List<UserSummary>> getUsersByIds(@RequestParam("ids") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }
        List<UserSummary> users = userRepository.findAllById(ids).stream()
                .map(u -> new UserSummary(u.getId(), u.getUuid() != null ? u.getUuid().toString() : null,
                        u.getFullName(), u.getDisplayName(), u.getProfilePictureUrl()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }

    /** Groups a user belongs to — used by quiz-service's student catalog. */
    @GetMapping("/users/{userId}/groups")
    public ResponseEntity<List<GroupSummaryResponse>> getUserGroups(@PathVariable Long userId) {
        List<GroupSummaryResponse> groups = studentGroupMemberRepository
                .findGroupsByUserId(userId).stream()
                .map(g -> new GroupSummaryResponse(g.getUuid(), g.getName()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(groups);
    }

    /** Batch group lookup by UUID — used to display group names on quizzes. */
    @GetMapping("/groups")
    public ResponseEntity<List<GroupSummaryResponse>> getGroupsByUuids(
            @RequestParam("uuids") List<String> uuids) {
        if (uuids == null || uuids.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }
        List<GroupSummaryResponse> groups = studentGroupRepository
                .findByUuidInAndDeletedAtIsNull(uuids).stream()
                .map(g -> new GroupSummaryResponse(g.getUuid(), g.getName()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(groups);
    }
}
