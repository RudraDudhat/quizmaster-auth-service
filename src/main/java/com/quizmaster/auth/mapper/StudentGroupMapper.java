package com.quizmaster.auth.mapper;

import com.quizmaster.auth.dto.GroupMemberResponse;
import com.quizmaster.auth.dto.GroupResponse;
import com.quizmaster.auth.entity.StudentGroup;
import com.quizmaster.auth.entity.StudentGroupMember;
import org.springframework.stereotype.Component;

/**
 * Plain (non-MapStruct) mapper — auth-service does not pull in MapStruct.
 * Both responses expose UUIDs, never internal Long ids.
 */
@Component
public class StudentGroupMapper {

    public GroupResponse toResponse(StudentGroup group, int memberCount) {
        return GroupResponse.builder()
                .uuid(group.getUuid())
                .name(group.getName())
                .description(group.getDescription())
                .memberCount(memberCount)
                .createdAt(group.getCreatedAt())
                .build();
    }

    public GroupMemberResponse toMemberResponse(StudentGroupMember member) {
        return GroupMemberResponse.builder()
                .userUuid(member.getUser().getUuid().toString())
                .fullName(member.getUser().getFullName())
                .email(member.getUser().getEmail())
                .joinedAt(member.getJoinedAt())
                .build();
    }
}
