package com.qiraht.spring_lms_consumer.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.qiraht.spring_lms_consumer.dto.ProgressReportMessage;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReportIdempotencyGuardTest {

    private final UUID classId = UUID.randomUUID();

    private static ProgressReportMessage message(UUID classId, String email, LocalDateTime requestedAt) {
        return ProgressReportMessage.builder()
                .classId(classId)
                .recipientEmail(email)
                .requestedAt(requestedAt)
                .build();
    }

    @Test
    void firstOccurrenceIsNotADuplicate() {
        ReportIdempotencyGuard guard = new ReportIdempotencyGuard(300000);
        assertThat(guard.isDuplicate(message(classId, "ada@example.com", LocalDateTime.now())))
                .isFalse();
    }

    @Test
    void sameMessageWithinTtlIsADuplicate() {
        ReportIdempotencyGuard guard = new ReportIdempotencyGuard(300000);
        ProgressReportMessage message = message(classId, "ada@example.com", LocalDateTime.now());
        assertThat(guard.isDuplicate(message)).isFalse();
        assertThat(guard.isDuplicate(message)).isTrue();
    }

    @Test
    void expiredEntryStopsBeingADuplicate() throws InterruptedException {
        ReportIdempotencyGuard guard = new ReportIdempotencyGuard(50);
        ProgressReportMessage message = message(classId, "ada@example.com", LocalDateTime.now());
        assertThat(guard.isDuplicate(message)).isFalse();
        assertThat(guard.isDuplicate(message)).isTrue();
        Thread.sleep(70);
        assertThat(guard.isDuplicate(message)).isFalse();
    }

    @Test
    void nullOrMissingFieldsAreNeverDuplicates() {
        ReportIdempotencyGuard guard = new ReportIdempotencyGuard(300000);
        assertThat(guard.isDuplicate(null)).isFalse();
        assertThat(guard.isDuplicate(message(null, "ada@example.com", LocalDateTime.now())))
                .isFalse();
        assertThat(guard.isDuplicate(message(classId, null, LocalDateTime.now())))
                .isFalse();
    }
}
