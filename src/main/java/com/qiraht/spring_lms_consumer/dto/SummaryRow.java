package com.qiraht.spring_lms_consumer.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SummaryRow {
    private String className;
    private String studentName;
    private Integer totalMaterials;
    private Integer completedMaterials;
    private Integer totalAssignments;
    private Integer submittedAssignments;
    private BigDecimal averageScore;
    private Double completionPercentage;
}
