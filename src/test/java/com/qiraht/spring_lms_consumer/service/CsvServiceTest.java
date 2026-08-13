package com.qiraht.spring_lms_consumer.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.qiraht.spring_lms_consumer.dto.CsvFile;
import com.qiraht.spring_lms_consumer.dto.DetailRow;
import com.qiraht.spring_lms_consumer.dto.ProgressReport;
import com.qiraht.spring_lms_consumer.dto.SummaryRow;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvServiceTest {

    private final CsvService csvService = new CsvService();

    @Test
    void escapesLeadingFormulaInjections() {
        assertThat(csvService.escape("=1+1")).isEqualTo("'=1+1");
        assertThat(csvService.escape("+SUM(A1)")).isEqualTo("'+SUM(A1)");
        assertThat(csvService.escape("-cmd()")).isEqualTo("'-cmd()");
        assertThat(csvService.escape("@import")).isEqualTo("'@import");
    }

    @Test
    void prefixTakesPrecedenceThenAppliesQuoting() {
        assertThat(csvService.escape("=A,B")).isEqualTo("\"'=A,B\"");
    }

    @Test
    void returnsEmptyForNull() {
        assertThat(csvService.escape(null)).isEmpty();
    }

    @Test
    void returnsEmptyForEmptyString() {
        assertThat(csvService.escape("")).isEmpty();
    }

    @Test
    void quotesCommaContainingValue() {
        assertThat(csvService.escape("hello, world")).isEqualTo("\"hello, world\"");
    }

    @Test
    void doublesEmbeddedQuotes() {
        assertThat(csvService.escape("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
    }

    @Test
    void quotesNewlineContainingValue() {
        assertThat(csvService.escape("line1\nline2")).isEqualTo("\"line1\nline2\"");
    }

    @Test
    void leavesPlainValueUntouched() {
        assertThat(csvService.escape("Ada Lovelace")).isEqualTo("Ada Lovelace");
    }

    @Test
    void generatedDetailCsvNeutralizesFormulaInUserData() {
        ProgressReport report = new ProgressReport(
                "Math",
                List.of(SummaryRow.builder()
                        .className("Math")
                        .studentName("=cmd()")
                        .totalMaterials(1)
                        .completedMaterials(1)
                        .totalAssignments(1)
                        .submittedAssignments(1)
                        .averageScore(null)
                        .completionPercentage(100.0)
                        .build()),
                List.of(DetailRow.builder()
                        .studentName("+SUM(A1)")
                        .type("Assignment")
                        .title("Quiz")
                        .completed(true)
                        .score(null)
                        .build()));

        String summary = csvFor(report, "summary.csv");
        String detail = csvFor(report, "detail.csv");

        assertThat(summary).contains("'=cmd()");
        assertThat(detail).contains("'+SUM(A1)");
    }

    private String csvFor(ProgressReport report, String name) {
        CsvFile file = csvService.generate(report).stream()
                .filter(f -> f.filename().equals(name))
                .findFirst()
                .orElseThrow();
        return new String(file.content(), StandardCharsets.UTF_8).trim();
    }
}
