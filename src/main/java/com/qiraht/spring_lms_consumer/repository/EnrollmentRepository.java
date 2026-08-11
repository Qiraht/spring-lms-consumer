package com.qiraht.spring_lms_consumer.repository;

import com.qiraht.spring_lms_consumer.Enum.ClassRole;
import com.qiraht.spring_lms_consumer.entity.Enrollment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    List<Enrollment> findByClassesIdAndRole(UUID classId, ClassRole role);
}
