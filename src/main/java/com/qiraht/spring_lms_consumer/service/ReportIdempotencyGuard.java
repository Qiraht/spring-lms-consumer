package com.qiraht.spring_lms_consumer.service;

import com.qiraht.spring_lms_consumer.dto.ProgressReportMessage;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ReportIdempotencyGuard {

    private static final long CLEANUP_EVERY_N = 1000;

    private final ConcurrentMap<String, Long> seen = new ConcurrentHashMap<>();
    private final long ttlMillis;
    private long insertsSinceCleanup = 0;

    public ReportIdempotencyGuard(@Value("${report.idempotency.ttl-ms:300000}") long ttlMillis) {
        this.ttlMillis = ttlMillis;
    }

    public boolean isDuplicate(ProgressReportMessage message) {
        String key = key(message);
        if (key == null) {
            return false;
        }
        long now = nowMillis();
        Long previous = seen.putIfAbsent(key, now);
        if (previous == null) {
            maybeCleanup();
            return false;
        }
        if (now - previous > ttlMillis) {
            seen.replace(key, now);
            maybeCleanup();
            return false;
        }
        return true;
    }

    private void maybeCleanup() {
        if (++insertsSinceCleanup < CLEANUP_EVERY_N) {
            return;
        }
        insertsSinceCleanup = 0;
        long cutoff = nowMillis() - ttlMillis;
        seen.entrySet().removeIf(e -> e.getValue() < cutoff);
    }

    private static String key(ProgressReportMessage message) {
        if (message == null || message.getClassId() == null || message.getRecipientEmail() == null) {
            return null;
        }
        return message.getClassId() + "|" + message.getRecipientEmail() + "|" + message.getRequestedAt();
    }

    private static long nowMillis() {
        return Instant.now().toEpochMilli();
    }
}
