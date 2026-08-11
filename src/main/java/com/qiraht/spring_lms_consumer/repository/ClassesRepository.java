package com.qiraht.spring_lms_consumer.repository;

import com.qiraht.spring_lms_consumer.entity.Classes;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClassesRepository extends JpaRepository<Classes, UUID> {}
