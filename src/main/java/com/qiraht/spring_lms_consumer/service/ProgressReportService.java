package com.qiraht.spring_lms_consumer.service;

import com.qiraht.spring_lms_consumer.Enum.ClassRole;
import com.qiraht.spring_lms_consumer.dto.DetailRow;
import com.qiraht.spring_lms_consumer.dto.ProgressReport;
import com.qiraht.spring_lms_consumer.dto.SummaryRow;
import com.qiraht.spring_lms_consumer.entity.Assignment;
import com.qiraht.spring_lms_consumer.entity.AssignmentSubmission;
import com.qiraht.spring_lms_consumer.entity.Material;
import com.qiraht.spring_lms_consumer.entity.StudentProgress;
import com.qiraht.spring_lms_consumer.entity.User;
import com.qiraht.spring_lms_consumer.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

        List<SummaryRow> summaries = new ArrayList<>();
        List<DetailRow> details = new ArrayList<>();

        enrollmentRepository.findByClassesIdAndRole(classId, ClassRole.STUDENT).forEach(enrollment -> {
            User student = enrollment.getUser();
            UUID studentId = student.getId();
            String studentName = student.getFirstName() + " " + student.getLastName();

            summaries.add(buildSummary(classId, studentId, className, studentName));
            details.addAll(buildDetails(classId, studentId, studentName));
        });

        return new ProgressReport(className, summaries, details);
    }

    private SummaryRow buildSummary(UUID classId, UUID studentId, String className, String studentName) {
        Integer totalMaterials = (int) materialRepository.countByClassesId(classId);
        Integer completedMaterials =
                (int) progressRepository.countCompletedMaterialsByUserIdAndClassId(studentId, classId);

        Integer totalAssignments = (int) assignmentRepository.countByClassesId(classId);
        Integer submittedAssignments = (int) submissionRepository.countByUserIdAndClassId(studentId, classId);

        Double averageScoreDouble = submissionRepository.getAverageScoreByUserIdAndClassId(studentId, classId);
        BigDecimal averageScore = averageScoreDouble != null
                ? BigDecimal.valueOf(averageScoreDouble).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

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

    private List<DetailRow> buildDetails(UUID classId, UUID studentId, String studentName) {
        List<DetailRow> details = new ArrayList<>();

        for (Material material : materialRepository.findByClassesId(classId)) {
            boolean completed = progressRepository
                    .findByUserIdAndMaterialId(studentId, material.getId())
                    .map(StudentProgress::getIsCompleted)
                    .orElse(false);
            details.add(DetailRow.builder()
                    .studentName(studentName)
                    .type("MATERIAL")
                    .title(material.getTitle())
                    .completed(completed)
                    .build());
        }

        for (Assignment assignment : assignmentRepository.findByClassesId(classId)) {
            boolean completed = progressRepository
                    .findByUserIdAndAssignmentId(studentId, assignment.getId())
                    .map(StudentProgress::getIsCompleted)
                    .orElse(false);
            Optional<AssignmentSubmission> submission =
                    submissionRepository.findByAssignmentIdAndUserId(assignment.getId(), studentId);
            details.add(DetailRow.builder()
                    .studentName(studentName)
                    .type("ASSIGNMENT")
                    .title(assignment.getTitle())
                    .dueDate(assignment.getDueDate())
                    .completed(completed)
                    .score(submission.map(AssignmentSubmission::getScore).orElse(null))
                    .build());
        }

        return details;
    }
}
