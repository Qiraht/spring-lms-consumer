package com.qiraht.spring_lms_consumer.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DetailRow {
    private String studentName;
    private String type;
    private String title;
    private LocalDateTime dueDate;
    private Boolean completed;
    private BigDecimal score;
}
