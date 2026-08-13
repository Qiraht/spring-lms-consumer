package com.qiraht.spring_lms_consumer.service;

import com.qiraht.spring_lms_consumer.dto.CsvFile;
import com.qiraht.spring_lms_consumer.dto.ProgressReport;
import com.qiraht.spring_lms_consumer.dto.ProgressReportMessage;
import com.rabbitmq.client.Channel;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProgressReportExporter {

    private static final String BREAKER_NAME = "report-export";

    private final ProgressReportService reportService;
    private final CsvService csvService;
    private final MailService mailService;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    @CircuitBreaker(name = BREAKER_NAME, fallbackMethod = "exportFallback")
    public void exportReportAndSend(ProgressReportMessage message, Channel channel, long deliveryTag)
            throws IOException {
        ProgressReport report = reportService.buildReport(message.getClassId());
        List<CsvFile> files = csvService.generate(report);
        mailService.sendReport(
                message.getRecipientEmail(),
                "Progress Report — " + report.className(),
                "Progress report for " + report.className() + " is attached.",
                files);

        channel.basicAck(deliveryTag, false);
        log.info("Progress report for class {} sent to {}", message.getClassId(), message.getRecipientEmail());
    }

    public void exportFallback(ProgressReportMessage message, Channel channel, long deliveryTag, Throwable throwable)
            throws IOException {
        io.github.resilience4j.circuitbreaker.CircuitBreaker breaker =
                circuitBreakerRegistry.circuitBreaker(BREAKER_NAME);
        io.github.resilience4j.circuitbreaker.CircuitBreaker.State state = breaker.getState();
        if (state == io.github.resilience4j.circuitbreaker.CircuitBreaker.State.OPEN
                || state == io.github.resilience4j.circuitbreaker.CircuitBreaker.State.HALF_OPEN) {
            log.error(
                    "Export failed for class {}, circuit {} — requeueing while unavailable",
                    message != null ? message.getClassId() : "unknown",
                    state,
                    throwable);
            channel.basicNack(deliveryTag, false, true);
        } else {
            log.error(
                    "Export failed for class {}, circuit {} — rejecting to DLQ",
                    message != null ? message.getClassId() : "unknown",
                    state,
                    throwable);
            channel.basicReject(deliveryTag, false);
        }
    }
}
