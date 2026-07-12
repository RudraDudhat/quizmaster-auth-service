package com.quizmaster.auth.repository;

import com.quizmaster.auth.entity.StudentGroup;
import com.quizmaster.auth.entity.StudentGroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentGroupMemberRepository
        extends JpaRepository<StudentGroupMember, StudentGroupMember.StudentGroupMemberId> {

    List<StudentGroupMember> findByGroupId(Long groupId);

    List<StudentGroupMember> findByUserId(Long userId);

    int countByGroupId(Long groupId);

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);

    @Modifying
    @Query("DELETE FROM StudentGroupMember m WHERE m.group.id = :groupId AND m.user.id = :userId")
    void deleteByGroupIdAndUserId(@Param("groupId") Long groupId, @Param("userId") Long userId);

    /** All non-deleted groups a user belongs to. */
    @Query("""
            SELECT m.group FROM StudentGroupMember m
            WHERE m.user.id = :userId
              AND m.group.deletedAt IS NULL
            """)
    List<StudentGroup> findGroupsByUserId(@Param("userId") Long userId);
}
