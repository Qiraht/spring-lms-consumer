package com.qiraht.spring_lms_consumer.repository;

import com.qiraht.spring_lms_consumer.entity.Assignment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {
    List<Assignment> findByClassesId(UUID classesId);

    long countByClassesId(UUID classesId);
}
