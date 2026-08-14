package com.qiraht.spring_lms_consumer.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.qiraht.spring_lms_consumer.dto.DetailRow;
import com.qiraht.spring_lms_consumer.dto.ProgressReport;
import com.qiraht.spring_lms_consumer.dto.SummaryRow;
import com.qiraht.spring_lms_consumer.entity.Assignment;
import com.qiraht.spring_lms_consumer.entity.AssignmentSubmission;
import com.qiraht.spring_lms_consumer.entity.Classes;
import com.qiraht.spring_lms_consumer.entity.Enrollment;
import com.qiraht.spring_lms_consumer.entity.Material;
import com.qiraht.spring_lms_consumer.entity.StudentProgress;
import com.qiraht.spring_lms_consumer.entity.User;
import com.qiraht.spring_lms_consumer.enums.ClassRole;
import com.qiraht.spring_lms_consumer.enums.UserRole;
import com.qiraht.spring_lms_consumer.repository.AssignmentRepository;
import com.qiraht.spring_lms_consumer.repository.AssignmentSubmissionRepository;
import com.qiraht.spring_lms_consumer.repository.ClassesRepository;
import com.qiraht.spring_lms_consumer.repository.EnrollmentRepository;
import com.qiraht.spring_lms_consumer.repository.MaterialRepository;
import com.qiraht.spring_lms_consumer.repository.StudentProgressRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@ActiveProfiles("test")
@SpringBootTest(
        properties = {
            "spring.rabbitmq.listener.simple.auto-startup=false",
            "spring.jpa.properties.hibernate.generate_statistics=true"
        })
@Transactional
class ProgressReportServiceNPlusOneTest {

    @Autowired
    private ProgressReportService reportService;

    @Autowired
    private ClassesRepository classesRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private MaterialRepository materialRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private StudentProgressRepository progressRepository;

    @Autowired
    private AssignmentSubmissionRepository submissionRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private Classes classes;

    @BeforeEach
    void seed() {
        classes = classesRepository.save(
                Classes.builder().name("Mathematics").description("Daily").build());

        User ada = user("Ada", "Lovelace");
        User bob = user("Bob", "Barker");
        User carol = user("Carol", "Cass");
        enroll(ada);
        enroll(bob);
        enroll(carol);

        Material m1 = material(classes, "Lesson 1");
        Material m2 = material(classes, "Lesson 2");
        Assignment a1 = assignment(classes, "Quiz 1");
        Assignment a2 = assignment(classes, "Quiz 2");

        progress(ada, m1, null, true);
        progress(bob, m2, null, true);
        progress(ada, null, a1, true);

        submission(ada, a1, new BigDecimal("80"));

        em.flush();
        em.clear();
    }

    @Test
    void buildsCorrectReportInOneConstantNumberOfQueries() {
        Statistics statistics =
                entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        ProgressReport report = reportService.buildReport(classes.getId());

        List<SummaryRow> summaries = report.summaries();
        assertThat(summaries).hasSize(3);

        SummaryRow ada = summary(summaries, "Ada Lovelace");
        assertThat(ada.getTotalMaterials()).isEqualTo(2);
        assertThat(ada.getCompletedMaterials()).isEqualTo(1);
        assertThat(ada.getTotalAssignments()).isEqualTo(2);
        assertThat(ada.getSubmittedAssignments()).isEqualTo(1);
        assertThat(ada.getAverageScore()).isEqualByComparingTo(new BigDecimal("80.00"));
        assertThat(ada.getCompletionPercentage()).isEqualTo(50.0);

        SummaryRow bob = summary(summaries, "Bob Barker");
        assertThat(bob.getCompletedMaterials()).isEqualTo(1);
        assertThat(bob.getSubmittedAssignments()).isZero();
        assertThat(bob.getAverageScore()).isEqualByComparingTo(BigDecimal.ZERO.setScale(2));
        assertThat(bob.getCompletionPercentage()).isEqualTo(25.0);

        SummaryRow carol = summary(summaries, "Carol Cass");
        assertThat(carol.getCompletedMaterials()).isZero();
        assertThat(carol.getSubmittedAssignments()).isZero();
        assertThat(carol.getAverageScore()).isEqualByComparingTo(BigDecimal.ZERO.setScale(2));
        assertThat(carol.getCompletionPercentage()).isZero();

        List<DetailRow> adaDetails = details(report.details(), "Ada Lovelace");
        assertThat(adaDetails).hasSize(4);
        assertThat(adaDetails.get(0).getType()).isEqualTo("MATERIAL");
        assertThat(adaDetails.get(0).getCompleted()).isTrue();
        assertThat(adaDetails.get(1).getType()).isEqualTo("MATERIAL");
        assertThat(adaDetails.get(1).getCompleted()).isFalse();
        assertThat(adaDetails.get(2).getType()).isEqualTo("ASSIGNMENT");
        assertThat(adaDetails.get(2).getCompleted()).isTrue();
        assertThat(adaDetails.get(2).getScore()).isEqualByComparingTo(new BigDecimal("80"));
        assertThat(adaDetails.get(3).getType()).isEqualTo("ASSIGNMENT");
        assertThat(adaDetails.get(3).getScore()).isNull();

        long queries = statistics.getQueryExecutionCount();
        assertThat(queries).isLessThanOrEqualTo(8);
    }

    private User user(String first, String last) {
        User user = User.builder()
                .firstName(first)
                .lastName(last)
                .email((first + "." + last).toLowerCase() + "@example.com")
                .role(UserRole.USER)
                .build();
        em.persist(user);
        return user;
    }

    private void enroll(User user) {
        enrollmentRepository.save(Enrollment.builder()
                .classes(classes)
                .user(user)
                .role(ClassRole.STUDENT)
                .build());
    }

    private Material material(Classes c, String title) {
        return materialRepository.save(
                Material.builder().title(title).attachment("att").classes(c).build());
    }

    private Assignment assignment(Classes c, String title) {
        return assignmentRepository.save(
                Assignment.builder().title(title).attachment("att").classes(c).build());
    }

    private void progress(User user, Material material, Assignment assignment, boolean completed) {
        StudentProgress p = StudentProgress.builder()
                .user(user)
                .material(material)
                .assignment(assignment)
                .isCompleted(completed)
                .build();
        progressRepository.save(p);
    }

    private void submission(User user, Assignment assignment, BigDecimal score) {
        submissionRepository.save(AssignmentSubmission.builder()
                .user(user)
                .assignment(assignment)
                .attachment("att")
                .score(score)
                .build());
    }

    private static SummaryRow summary(List<SummaryRow> rows, String name) {
        return rows.stream()
                .filter(r -> r.getStudentName().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private static List<DetailRow> details(List<DetailRow> rows, String name) {
        return rows.stream().filter(r -> r.getStudentName().equals(name)).toList();
    }
}
