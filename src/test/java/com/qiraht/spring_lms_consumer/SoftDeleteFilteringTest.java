package com.qiraht.spring_lms_consumer;

import static org.assertj.core.api.Assertions.assertThat;

import com.qiraht.spring_lms_consumer.entity.Assignment;
import com.qiraht.spring_lms_consumer.entity.AssignmentSubmission;
import com.qiraht.spring_lms_consumer.entity.Classes;
import com.qiraht.spring_lms_consumer.entity.Material;
import com.qiraht.spring_lms_consumer.entity.StudentProgress;
import com.qiraht.spring_lms_consumer.entity.User;
import com.qiraht.spring_lms_consumer.repository.AssignmentRepository;
import com.qiraht.spring_lms_consumer.repository.AssignmentSubmissionRepository;
import com.qiraht.spring_lms_consumer.repository.MaterialRepository;
import com.qiraht.spring_lms_consumer.repository.StudentProgressRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class SoftDeleteFilteringTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private MaterialRepository materialRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private AssignmentSubmissionRepository assignmentSubmissionRepository;

    @Autowired
    private StudentProgressRepository studentProgressRepository;

    private User user;
    private Classes classes;

    @BeforeEach
    void setUp() {
        user = em.persist(User.builder()
                .firstName("Ada")
                .lastName("Lovelace")
                .email("ada@example.com")
                .build());
        classes = em.persist(
                Classes.builder().name("Mathematics").description("Daily").build());
    }

    @Test
    void materialListAndCountExcludeSoftDeletedRows() {
        em.persist(Material.builder()
                .title("m-active")
                .attachment("a")
                .user(user)
                .classes(classes)
                .build());
        Material deleted = Material.builder()
                .title("m-deleted")
                .attachment("a")
                .user(user)
                .classes(classes)
                .build();
        deleted.setDeletedAt(LocalDateTime.now());
        em.persist(deleted);
        em.flush();
        em.clear();

        List<Material> found = materialRepository.findByClassesId(classes.getId());

        assertThat(found).extracting(Material::getTitle).containsExactly("m-active");
        assertThat(materialRepository.countByClassesId(classes.getId())).isEqualTo(1);
    }

    @Test
    void assignmentListAndCountExcludeSoftDeletedRows() {
        em.persist(Assignment.builder()
                .title("a-active")
                .attachment("a")
                .user(user)
                .classes(classes)
                .build());
        Assignment deleted = Assignment.builder()
                .title("a-deleted")
                .attachment("a")
                .user(user)
                .classes(classes)
                .build();
        deleted.setDeletedAt(LocalDateTime.now());
        em.persist(deleted);
        em.flush();
        em.clear();

        List<Assignment> found = assignmentRepository.findByClassesId(classes.getId());

        assertThat(found).extracting(Assignment::getTitle).containsExactly("a-active");
        assertThat(assignmentRepository.countByClassesId(classes.getId())).isEqualTo(1);
    }

    @Test
    void assignmentSubmissionCountAndAverageExcludeSoftDeletedRows() {
        Assignment assignment = em.persist(Assignment.builder()
                .title("quiz")
                .attachment("a")
                .classes(classes)
                .build());
        em.persist(AssignmentSubmission.builder()
                .assignment(assignment)
                .user(user)
                .attachment("a")
                .score(new BigDecimal("100"))
                .build());
        AssignmentSubmission deleted = AssignmentSubmission.builder()
                .assignment(assignment)
                .user(user)
                .attachment("a")
                .score(new BigDecimal("10"))
                .build();
        deleted.setDeletedAt(LocalDateTime.now());
        em.persist(deleted);
        em.flush();
        em.clear();

        assertThat(assignmentSubmissionRepository.countByUserIdAndClassId(user.getId(), classes.getId()))
                .isEqualTo(1);
        assertThat(assignmentSubmissionRepository.getAverageScoreByUserIdAndClassId(user.getId(), classes.getId()))
                .isEqualByComparingTo(100.0);
    }

    @Test
    void completedMaterialsCountExcludesSoftDeletedRows() {
        Assignment assignment = em.persist(Assignment.builder()
                .title("quiz")
                .attachment("a")
                .classes(classes)
                .build());
        Material material = em.persist(Material.builder()
                .title("lesson")
                .attachment("a")
                .classes(classes)
                .build());
        em.persist(StudentProgress.builder()
                .user(user)
                .material(material)
                .isCompleted(true)
                .build());
        StudentProgress deleted = StudentProgress.builder()
                .user(user)
                .assignment(assignment)
                .isCompleted(true)
                .build();
        deleted.setDeletedAt(LocalDateTime.now());
        em.persist(deleted);
        em.flush();
        em.clear();

        assertThat(studentProgressRepository.countCompletedMaterialsByUserIdAndClassId(user.getId(), classes.getId()))
                .isEqualTo(1);
    }
}
