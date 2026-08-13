package com.qiraht.spring_lms_consumer.repository;

import com.qiraht.spring_lms_consumer.entity.StudentProgress;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentProgressRepository extends JpaRepository<StudentProgress, UUID> {
    @Query(
            """
            SELECT COUNT(p) FROM StudentProgress p WHERE p.user.id = :userId AND p.material.classes.id = :classId AND p.isCompleted = true
            """)
    long countCompletedMaterialsByUserIdAndClassId(@Param("userId") UUID userId, @Param("classId") UUID classId);

    @Query(
            """
            SELECT p FROM StudentProgress p
            LEFT JOIN p.material m
            LEFT JOIN p.assignment a
            WHERE p.user.id IN :userIds
              AND (m.classes.id = :classId OR a.classes.id = :classId)
            """)
    List<StudentProgress> findAllForClass(@Param("userIds") Collection<UUID> userIds, @Param("classId") UUID classId);
}
