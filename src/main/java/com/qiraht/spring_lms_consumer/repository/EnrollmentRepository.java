package com.qiraht.spring_lms_consumer.repository;

import com.qiraht.spring_lms_consumer.entity.Enrollment;
import com.qiraht.spring_lms_consumer.enums.ClassRole;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    @Query(
            """
            SELECT e FROM Enrollment e
            JOIN FETCH e.user
            WHERE e.classes.id = :classId AND e.role = :role
            """)
    List<Enrollment> findByClassesIdAndRoleWithUser(@Param("classId") UUID classId, @Param("role") ClassRole role);
}
