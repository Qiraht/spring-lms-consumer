package com.qiraht.spring_lms_consumer.service;

import com.qiraht.spring_lms_consumer.enums.ClassRole;
import com.qiraht.spring_lms_consumer.dto.DetailRow;
import com.qiraht.spring_lms_consumer.dto.ProgressReport;
import com.qiraht.spring_lms_consumer.dto.SummaryRow;
import com.qiraht.spring_lms_consumer.entity.Assignment;
import com.qiraht.spring_lms_consumer.entity.AssignmentSubmission;
import com.qiraht.spring_lms_consumer.entity.Enrollment;
import com.qiraht.spring_lms_consumer.entity.Material;
import com.qiraht.spring_lms_consumer.entity.StudentProgress;
import com.qiraht.spring_lms_consumer.entity.User;
import com.qiraht.spring_lms_consumer.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ProgressReportService {

    private final ClassesRepository classesRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final MaterialRepository materialRepository;
    private final AssignmentRepository assignmentRepository;
    private final StudentProgressRepository progressRepository;
    private final AssignmentSubmissionRepository submissionRepository;

    @Transactional(readOnly = true)
    public ProgressReport buildReport(UUID classId) {
        String className = classesRepository
                .findById(classId)
                .orElseThrow(() -> new IllegalArgumentException("Class not found: " + classId))
                .getName();

        List<Enrollment> enrollments = enrollmentRepository.findByClassesIdAndRoleWithUser(classId, ClassRole.STUDENT);
        List<User> students = enrollments.stream().map(Enrollment::getUser).toList();
        List<UUID> studentIds = students.stream().map(User::getId).toList();
        List<String> studentNames =
                students.stream().map(ProgressReportService::studentName).toList();

        List<Material> materials = materialRepository.findByClassesId(classId);
        List<Assignment> assignments = assignmentRepository.findByClassesId(classId);
        int totalMaterials = materials.size();
        int totalAssignments = assignments.size();

        Map<UUID, Map<UUID, StudentProgress>> progressByMaterial = new HashMap<>();
        Map<UUID, Map<UUID, StudentProgress>> progressByAssignment = new HashMap<>();
        Map<UUID, List<AssignmentSubmission>> submissionsByStudent = new HashMap<>();
        Map<UUID, Map<UUID, AssignmentSubmission>> submissionByAssignment = new HashMap<>();

        if (!studentIds.isEmpty()) {
            for (StudentProgress progress : progressRepository.findAllForClass(studentIds, classId)) {
                if (progress.getMaterial() != null) {
                    progressByMaterial
                            .computeIfAbsent(progress.getUser().getId(), k -> new HashMap<>())
                            .put(progress.getMaterial().getId(), progress);
                }
                if (progress.getAssignment() != null) {
                    progressByAssignment
                            .computeIfAbsent(progress.getUser().getId(), k -> new HashMap<>())
                            .put(progress.getAssignment().getId(), progress);
                }
            }
            for (AssignmentSubmission submission : submissionRepository.findAllForClass(studentIds, classId)) {
                submissionsByStudent
                        .computeIfAbsent(submission.getUser().getId(), k -> new ArrayList<>())
                        .add(submission);
                submissionByAssignment
                        .computeIfAbsent(submission.getUser().getId(), k -> new HashMap<>())
                        .put(submission.getAssignment().getId(), submission);
            }
        }

        List<SummaryRow> summaries = new ArrayList<>();
        List<DetailRow> details = new ArrayList<>();

        for (int i = 0; i < students.size(); i++) {
            UUID studentId = studentIds.get(i);
            String studentName = studentNames.get(i);
            List<AssignmentSubmission> studentSubmissions = submissionsByStudent.getOrDefault(studentId, List.of());

            summaries.add(buildSummary(
                    className,
                    studentName,
                    totalMaterials,
                    totalAssignments,
                    countCompletedMaterials(progressByMaterial.get(studentId)),
                    studentSubmissions.size(),
                    averageScore(studentSubmissions)));

            details.addAll(buildDetails(
                    studentId,
                    studentName,
                    materials,
                    assignments,
                    progressByMaterial.get(studentId),
                    progressByAssignment.get(studentId),
                    submissionByAssignment.get(studentId)));
        }

        return new ProgressReport(className, summaries, details);
    }

    private static String studentName(User student) {
        return Stream.of(student.getFirstName(), student.getLastName())
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(" "));
    }

    private static int countCompletedMaterials(Map<UUID, StudentProgress> materialProgress) {
        if (materialProgress == null) {
            return 0;
        }
        return (int) materialProgress.values().stream()
                .filter(StudentProgress::getIsCompleted)
                .count();
    }

    private static BigDecimal averageScore(List<AssignmentSubmission> submissions) {
        if (submissions.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum =
                submissions.stream().map(AssignmentSubmission::getScore).reduce(BigDecimal.ZERO, BigDecimal::add);
        return BigDecimal.valueOf(sum.doubleValue() / submissions.size()).setScale(2, RoundingMode.HALF_UP);
    }

    private static SummaryRow buildSummary(
            String className,
            String studentName,
            int totalMaterials,
            int totalAssignments,
            int completedMaterials,
            int submittedAssignments,
            BigDecimal averageScore) {
        int totalTrackableItems = totalMaterials + totalAssignments;
        int totalCompletedItems = completedMaterials + submittedAssignments;

        Double completionPercentage = 0.0;
        if (totalTrackableItems > 0) {
            completionPercentage = ((double) totalCompletedItems / totalTrackableItems) * 100.0;
        }

        return SummaryRow.builder()
                .className(className)
                .studentName(studentName)
                .totalMaterials(totalMaterials)
                .completedMaterials(completedMaterials)
                .totalAssignments(totalAssignments)
                .submittedAssignments(submittedAssignments)
                .averageScore(averageScore)
                .completionPercentage(completionPercentage)
                .build();
    }

    private static List<DetailRow> buildDetails(
            UUID studentId,
            String studentName,
            List<Material> materials,
            List<Assignment> assignments,
            Map<UUID, StudentProgress> materialProgress,
            Map<UUID, StudentProgress> assignmentProgress,
            Map<UUID, AssignmentSubmission> submissions) {
        List<DetailRow> details = new ArrayList<>();

        for (Material material : materials) {
            boolean completed = materialProgress != null
                    && materialProgress.containsKey(material.getId())
                    && materialProgress.get(material.getId()).getIsCompleted();
            details.add(DetailRow.builder()
                    .studentName(studentName)
                    .type("MATERIAL")
                    .title(material.getTitle())
                    .completed(completed)
                    .build());
        }

        for (Assignment assignment : assignments) {
            boolean completed = assignmentProgress != null
                    && assignmentProgress.containsKey(assignment.getId())
                    && assignmentProgress.get(assignment.getId()).getIsCompleted();
            AssignmentSubmission submission = submissions != null ? submissions.get(assignment.getId()) : null;
            details.add(DetailRow.builder()
                    .studentName(studentName)
                    .type("ASSIGNMENT")
                    .title(assignment.getTitle())
                    .dueDate(assignment.getDueDate())
                    .completed(completed)
                    .score(submission != null ? submission.getScore() : null)
                    .build());
        }

        return details;
    }
}
