package com.quizmaster.auth.repository;

import com.quizmaster.auth.entity.StudentGroup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentGroupRepository extends JpaRepository<StudentGroup, Long> {

    Optional<StudentGroup> findByUuidAndDeletedAtIsNull(String uuid);

    List<StudentGroup> findByDeletedAtIsNull();

    Page<StudentGroup> findByDeletedAtIsNull(Pageable pageable);

    List<StudentGroup> findByUuidInAndDeletedAtIsNull(Collection<String> uuids);

    /** Is there a live group with this name (any letter case)? */
    boolean existsByNameIgnoreCaseAndDeletedAtIsNull(String name);

    /** Same check, ignoring the group being renamed. */
    boolean existsByNameIgnoreCaseAndDeletedAtIsNullAndUuidNot(String name, String uuid);
}
