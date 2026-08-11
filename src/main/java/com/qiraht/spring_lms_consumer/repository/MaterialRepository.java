package com.qiraht.spring_lms_consumer.repository;

import com.qiraht.spring_lms_consumer.entity.Material;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MaterialRepository extends JpaRepository<Material, UUID> {
    List<Material> findByClassesId(UUID classesId);

    long countByClassesId(UUID classesId);
}
