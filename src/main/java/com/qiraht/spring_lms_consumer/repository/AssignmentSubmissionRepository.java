package com.qiraht.spring_lms_consumer.repository;

import com.qiraht.spring_lms_consumer.entity.AssignmentSubmission;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, UUID> {
    Optional<AssignmentSubmission> findByAssignmentIdAndUserId(UUID assignmentId, UUID userId);

    @Query(
            "SELECT COUNT(s) FROM AssignmentSubmission s WHERE s.user.id = :userId AND s.assignment.classes.id = :classId")
    long countByUserIdAndClassId(@Param("userId") UUID userId, @Param("classId") UUID classId);

    @Query(
            "SELECT AVG(s.score) FROM AssignmentSubmission s WHERE s.user.id = :userId AND s.assignment.classes.id = :classId")
    Double getAverageScoreByUserIdAndClassId(@Param("userId") UUID userId, @Param("classId") UUID classId);
}
