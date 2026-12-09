package com.quizmaster.auth.service;

import com.quizmaster.auth.dto.AddMembersRequest;
import com.quizmaster.auth.dto.AddMembersResponse;
import com.quizmaster.auth.dto.CreateGroupRequest;
import com.quizmaster.auth.dto.GroupMemberResponse;
import com.quizmaster.auth.dto.GroupResponse;
import com.quizmaster.auth.dto.UpdateGroupRequest;
import com.quizmaster.auth.entity.StudentGroup;
import com.quizmaster.auth.entity.StudentGroupMember;
import com.quizmaster.auth.entity.User;
import com.quizmaster.auth.enums.UserRole;
import com.quizmaster.auth.exception.BadRequestException;
import com.quizmaster.auth.exception.ResourceNotFoundException;
import com.quizmaster.auth.mapper.StudentGroupMapper;
import com.quizmaster.auth.repository.StudentGroupMemberRepository;
import com.quizmaster.auth.repository.StudentGroupRepository;
import com.quizmaster.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Student group management. Lives in auth-service because groups, members and
 * users are all auth-owned — every operation resolves locally, no cross-service
 * calls. The internal contract used by quiz-service lives in
 * InternalGroupController; this is the admin/student-facing management side.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StudentGroupService {

    private final StudentGroupRepository studentGroupRepository;
    private final StudentGroupMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final StudentGroupMapper groupMapper;

    // ─── Create ──────────────────────────────────────────

    @Transactional
    public GroupResponse createGroup(CreateGroupRequest request, String adminEmail) {
        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));

        // Two groups with the same name cannot be told apart when assigning quizzes.
        String name = request.getName() == null ? "" : request.getName().trim();
        if (studentGroupRepository.existsByNameIgnoreCaseAndDeletedAtIsNull(name)) {
            throw new BadRequestException("A group named \"" + name + "\" already exists");
        }

        StudentGroup group = StudentGroup.builder()
                .name(name)
                .description(request.getDescription())
                .createdBy(admin)
                .build();

        group = studentGroupRepository.save(group);
        return groupMapper.toResponse(group, 0);
    }

    // ─── Read ────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<GroupResponse> getAllGroups(Pageable pageable) {
        return studentGroupRepository.findByDeletedAtIsNull(pageable)
                .map(group -> groupMapper.toResponse(group, memberRepository.countByGroupId(group.getId())));
    }

    @Transactional(readOnly = true)
    public GroupResponse getGroupByUuid(String groupUuid) {
        StudentGroup group = findGroupOrThrow(groupUuid);
        return groupMapper.toResponse(group, memberRepository.countByGroupId(group.getId()));
    }

    // ─── Update ──────────────────────────────────────────

    @Transactional
    public GroupResponse updateGroup(String groupUuid, UpdateGroupRequest request) {
        StudentGroup group = findGroupOrThrow(groupUuid);

        if (request.getName() != null) {
            String name = request.getName().trim();
            if (studentGroupRepository.existsByNameIgnoreCaseAndDeletedAtIsNullAndUuidNot(name, group.getUuid())) {
                throw new BadRequestException("A group named \"" + name + "\" already exists");
            }
            group.setName(name);
        }
        if (request.getDescription() != null) {
            group.setDescription(request.getDescription());
        }

        group = studentGroupRepository.save(group);
        return groupMapper.toResponse(group, memberRepository.countByGroupId(group.getId()));
    }

    // ─── Soft delete ─────────────────────────────────────

    @Transactional
    public void deleteGroup(String groupUuid) {
        StudentGroup group = findGroupOrThrow(groupUuid);
        group.setDeletedAt(Instant.now());
        studentGroupRepository.save(group);
    }

    // ─── Members: add ────────────────────────────────────

    @Transactional
    public AddMembersResponse addMembers(String groupUuid, AddMembersRequest request) {
        StudentGroup group = findGroupOrThrow(groupUuid);
        Long groupId = group.getId();

        // Separate valid UUID strings from malformed ones.
        Map<String, UUID> parsedUuids = new LinkedHashMap<>();
        List<String> notFoundUuids = new ArrayList<>();
        for (String raw : request.getUserUuids()) {
            try {
                parsedUuids.put(raw, UUID.fromString(raw));
            } catch (IllegalArgumentException e) {
                notFoundUuids.add(raw); // malformed → treat as not found
            }
        }

        List<User> foundUsers = userRepository.findByUuidIn(new ArrayList<>(parsedUuids.values()));
        Set<String> foundByUuid = foundUsers.stream()
                .map(u -> u.getUuid().toString())
                .collect(Collectors.toSet());

        // Valid UUID but no such user.
        for (String raw : parsedUuids.keySet()) {
            if (!foundByUuid.contains(raw)) {
                notFoundUuids.add(raw);
            }
        }

        // Split found users into students vs wrong-role.
        List<String> invalidRoleUuids = new ArrayList<>();
        List<User> validStudents = new ArrayList<>();
        for (User user : foundUsers) {
            if (user.getRole() == UserRole.STUDENT) {
                validStudents.add(user);
            } else {
                invalidRoleUuids.add(user.getUuid().toString());
            }
        }

        int addedCount = 0;
        int skippedCount = 0;
        for (User student : validStudents) {
            if (memberRepository.existsByGroupIdAndUserId(groupId, student.getId())) {
                skippedCount++;
            } else {
                memberRepository.save(StudentGroupMember.builder()
                        .group(group)
                        .user(student)
                        .build());
                addedCount++;
            }
        }

        return AddMembersResponse.builder()
                .addedCount(addedCount)
                .skippedCount(skippedCount)
                .notFoundUuids(notFoundUuids)
                .invalidRoleUuids(invalidRoleUuids)
                .groupUuid(groupUuid)
                .memberCount(memberRepository.countByGroupId(groupId))
                .build();
    }

    // ─── Members: remove ─────────────────────────────────

    @Transactional
    public void removeMember(String groupUuid, String userUuid) {
        StudentGroup group = findGroupOrThrow(groupUuid);

        UUID parsedUserUuid;
        try {
            parsedUserUuid = UUID.fromString(userUuid);
        } catch (IllegalArgumentException e) {
            throw new ResourceNotFoundException("User not found");
        }

        User user = userRepository.findByUuid(parsedUserUuid)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!memberRepository.existsByGroupIdAndUserId(group.getId(), user.getId())) {
            throw new ResourceNotFoundException("Member not found in this group");
        }

        memberRepository.deleteByGroupIdAndUserId(group.getId(), user.getId());
    }

    // ─── Members: list ───────────────────────────────────

    @Transactional(readOnly = true)
    public List<GroupMemberResponse> getGroupMembers(String groupUuid) {
        StudentGroup group = findGroupOrThrow(groupUuid);
        return memberRepository.findByGroupId(group.getId()).stream()
                .sorted(Comparator.comparing(StudentGroupMember::getJoinedAt).reversed())
                .map(groupMapper::toMemberResponse)
                .collect(Collectors.toList());
    }

    // ─── Student's own groups ────────────────────────────

    @Transactional(readOnly = true)
    public List<GroupResponse> getGroupsForStudent(String studentEmail) {
        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return memberRepository.findGroupsByUserId(student.getId()).stream()
                .map(group -> groupMapper.toResponse(group, memberRepository.countByGroupId(group.getId())))
                .collect(Collectors.toList());
    }

    // ─── Helper ──────────────────────────────────────────

    private StudentGroup findGroupOrThrow(String groupUuid) {
        return studentGroupRepository.findByUuidAndDeletedAtIsNull(groupUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found"));
    }
}
