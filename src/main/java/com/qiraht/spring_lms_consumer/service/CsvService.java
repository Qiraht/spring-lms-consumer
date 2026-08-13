package com.qiraht.spring_lms_consumer.service;

import com.qiraht.spring_lms_consumer.dto.CsvFile;
import com.qiraht.spring_lms_consumer.dto.DetailRow;
import com.qiraht.spring_lms_consumer.dto.ProgressReport;
import com.qiraht.spring_lms_consumer.dto.SummaryRow;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CsvService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public List<CsvFile> generate(ProgressReport report) {
        return List.of(new CsvFile("summary.csv", summaryCsv(report)), new CsvFile("detail.csv", detailCsv(report)));
    }

    private String summaryCsv(ProgressReport report) {
        StringBuilder csv = new StringBuilder();
        csv.append(String.join(
                ",",
                "Class Name",
                "Student Name",
                "Total Materials",
                "Completed Materials",
                "Total Assignments",
                "Submitted Assignments",
                "Average Score",
                "Completion %"));
        csv.append("\n");

        for (SummaryRow row : report.summaries()) {
            csv.append(String.join(
                            ",",
                            escape(row.getClassName()),
                            escape(row.getStudentName()),
                            String.valueOf(row.getTotalMaterials()),
                            String.valueOf(row.getCompletedMaterials()),
                            String.valueOf(row.getTotalAssignments()),
                            String.valueOf(row.getSubmittedAssignments()),
                            formatScore(row.getAverageScore()),
                            formatPercentage(row.getCompletionPercentage())))
                    .append("\n");
        }
        return csv.toString();
    }

    private String detailCsv(ProgressReport report) {
        StringBuilder csv = new StringBuilder();
        csv.append(String.join(",", "Student Name", "Type", "Title", "Due Date", "Completed", "Score"));
        csv.append("\n");

        for (DetailRow row : report.details()) {
            csv.append(String.join(
                            ",",
                            escape(row.getStudentName()),
                            escape(row.getType()),
                            escape(row.getTitle()),
                            row.getDueDate() != null ? DATE_FORMAT.format(row.getDueDate()) : "",
                            String.valueOf(row.getCompleted()),
                            row.getScore() != null ? row.getScore().toPlainString() : ""))
                    .append("\n");
        }
        return csv.toString();
    }

    private String formatScore(BigDecimal score) {
        return score != null ? score.toPlainString() : "";
    }

    private String formatPercentage(Double percentage) {
        if (percentage == null) {
            return "";
        }
        return BigDecimal.valueOf(percentage).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    String escape(String value) {
        if (value == null) {
            return "";
        }
        if (isFormulaStart(value)) {
            value = "'" + value;
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private boolean isFormulaStart(String value) {
        if (value.isEmpty()) {
            return false;
        }
        char c = value.charAt(0);
        return c == '=' || c == '+' || c == '-' || c == '@';
    }
}
