package com.quizmaster.auth.service;

import com.quizmaster.auth.client.AnalyticsServiceClient;
import com.quizmaster.auth.dto.AdminStudentDetailResponse;
import com.quizmaster.auth.dto.AdminStudentListResponse;
import com.quizmaster.auth.dto.GroupResponse;
import com.quizmaster.auth.dto.StudentStatsResponse;
import com.quizmaster.auth.dto.UpdateStudentStatusRequest;
import com.quizmaster.auth.entity.StudentGroupMember;
import com.quizmaster.auth.entity.User;
import com.quizmaster.auth.enums.UserRole;
import com.quizmaster.auth.exception.BadRequestException;
import com.quizmaster.auth.exception.ResourceNotFoundException;
import com.quizmaster.auth.mapper.StudentGroupMapper;
import com.quizmaster.auth.repository.RefreshTokenRepository;
import com.quizmaster.auth.repository.StudentGroupMemberRepository;
import com.quizmaster.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Admin student management. Student identity, activation and group memberships
 * are all auth-owned. Performance stats are fetched from analytics-service
 * (a leaf service) — never computed here — so this stays within its bounded
 * context and creates no dependency cycle.
 *
 * Reset-attempts is NOT here: it mutates attempt data, so it lives on
 * attempt-service (POST /api/v1/admin/attempts/reset).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminStudentService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final StudentGroupMemberRepository memberRepository;
    private final StudentGroupMapper groupMapper;
    private final AnalyticsServiceClient analyticsServiceClient;

    // ─── List ────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<AdminStudentListResponse> getAllStudents(Pageable pageable, String keyword) {
        String kw = (keyword != null && !keyword.isBlank()) ? keyword.toLowerCase(Locale.ROOT) : null;

        if (kw == null) {
            return userRepository.findByRoleAndDeletedAtIsNull(UserRole.STUDENT, pageable)
                    .map(this::toListResponse);
        }

        List<User> matched = userRepository.findByRoleAndDeletedAtIsNull(UserRole.STUDENT).stream()
                .filter(u -> containsIgnoreCase(u.getFullName(), kw) || containsIgnoreCase(u.getEmail(), kw))
                .collect(Collectors.toList());

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), matched.size());
        List<User> pageContent = start >= matched.size() ? List.of() : matched.subList(start, end);

        return new PageImpl<>(pageContent, pageable, matched.size()).map(this::toListResponse);
    }

    // ─── Detail ──────────────────────────────────────────

    @Transactional(readOnly = true)
    public AdminStudentDetailResponse getStudentDetail(String userUuid) {
        User user = findStudentOrThrow(userUuid);

        StudentStatsResponse stats = fetchStats(user.getId());

        List<GroupResponse> groups = memberRepository.findByUserId(user.getId()).stream()
                .map(StudentGroupMember::getGroup)
                .filter(g -> g.getDeletedAt() == null)
                .map(g -> groupMapper.toResponse(g, memberRepository.countByGroupId(g.getId())))
                .collect(Collectors.toList());

        return AdminStudentDetailResponse.builder()
                .uuid(user.getUuid().toString())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .isActive(user.getIsActive())
                .xpPoints(user.getXpPoints())
                .streakDays(user.getStreakDays())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .profilePictureUrl(user.getProfilePictureUrl())
                .bio(user.getBio())
                .totalQuizzesTaken(stats.getTotalQuizzesTaken())
                .totalQuizzesPassed(stats.getTotalQuizzesPassed())
                .averageScore(stats.getAverageScore())
                .bestScore(stats.getBestScore())
                .passRate(stats.getPassRate())
                .recentAttempts(stats.getRecentAttempts())
                .groupMemberships(groups)
                .build();
    }

    // ─── Suspend / reinstate ─────────────────────────────

    @Transactional
    public AdminStudentListResponse setStudentStatus(String userUuid, UpdateStudentStatusRequest request) {
        User user = findStudentOrThrow(userUuid);
        user.setIsActive(request.getIsActive());

        if (Boolean.FALSE.equals(request.getIsActive())) {
            // Revoke all active sessions so a suspended student is logged out.
            refreshTokenRepository.revokeAllByUserId(user.getId());
        }
        userRepository.save(user);
        // TODO(kafka): publish an admin-message event so notification-service can
        // tell the student their account was suspended/reinstated.
        log.info("Student {} active status set to {} by admin", user.getUuid(), request.getIsActive());

        return toListResponse(user);
    }

    // ─── Helpers ─────────────────────────────────────────

    /** Best-effort stats — degrade to empty if analytics is unavailable. */
    private StudentStatsResponse fetchStats(Long userId) {
        try {
            StudentStatsResponse stats = analyticsServiceClient.getStudentStats(userId);
            return stats != null ? stats : emptyStats();
        } catch (Exception e) {
            log.warn("analytics-service unavailable for student {} stats: {}", userId, e.getMessage());
            return emptyStats();
        }
    }

    private StudentStatsResponse emptyStats() {
        return StudentStatsResponse.builder()
                .totalQuizzesTaken(0).totalQuizzesPassed(0)
                .averageScore(BigDecimal.ZERO).bestScore(BigDecimal.ZERO).passRate(BigDecimal.ZERO)
                .recentAttempts(List.of())
                .build();
    }

    private AdminStudentListResponse toListResponse(User u) {
        return AdminStudentListResponse.builder()
                .uuid(u.getUuid().toString())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .isActive(u.getIsActive())
                .xpPoints(u.getXpPoints())
                .streakDays(u.getStreakDays())
                .createdAt(u.getCreatedAt())
                .lastLoginAt(u.getLastLoginAt())
                .build();
    }

    private User findStudentOrThrow(String userUuid) {
        UUID parsed;
        try {
            parsed = UUID.fromString(userUuid);
        } catch (IllegalArgumentException e) {
            throw new ResourceNotFoundException("Student not found");
        }
        User user = userRepository.findByUuidAndDeletedAtIsNull(parsed)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        if (user.getRole() != UserRole.STUDENT) {
            throw new BadRequestException("User is not a student");
        }
        return user;
    }

    private boolean containsIgnoreCase(String source, String needle) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(needle);
    }
}
