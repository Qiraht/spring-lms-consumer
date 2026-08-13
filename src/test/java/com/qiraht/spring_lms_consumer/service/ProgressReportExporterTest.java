package com.qiraht.spring_lms_consumer.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.qiraht.spring_lms_consumer.dto.CsvFile;
import com.qiraht.spring_lms_consumer.dto.ProgressReport;
import com.qiraht.spring_lms_consumer.dto.ProgressReportMessage;
import com.rabbitmq.client.Channel;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProgressReportExporterTest {

    private final ProgressReportService reportService = mock(ProgressReportService.class);
    private final CsvService csvService = mock(CsvService.class);
    private final MailService mailService = mock(MailService.class);
    private final CircuitBreakerRegistry registry = CircuitBreakerRegistry.ofDefaults();
    private final Channel channel = mock(Channel.class);

    private final ProgressReportExporter exporter =
            new ProgressReportExporter(reportService, csvService, mailService, registry);

    @Test
    void acknowledgesAfterSuccessfulExport() throws Exception {
        ProgressReportMessage message = ProgressReportMessage.builder()
                .classId(UUID.randomUUID())
                .recipientEmail("ada@example.com")
                .build();
        when(reportService.buildReport(message.getClassId()))
                .thenReturn(new ProgressReport("Math", List.of(), List.of()));
        when(csvService.generate(any())).thenReturn(List.of(new CsvFile("summary.csv", "x")));

        exporter.exportReportAndSend(message, channel, 42L);

        verify(mailService).sendReport(eq("ada@example.com"), anyString(), anyString(), anyList());
        verify(channel).basicAck(42L, false);
        verify(channel, never()).basicNack(anyLong(), anyBoolean(), anyBoolean());
        verify(channel, never()).basicReject(anyLong(), anyBoolean());
    }

    @Test
    void fallbackRejectsToDlqWhileCircuitClosed() throws Exception {
        ProgressReportMessage message =
                ProgressReportMessage.builder().classId(UUID.randomUUID()).build();

        exporter.exportFallback(message, channel, 7L, new IllegalStateException("smtp down"));

        verify(channel).basicReject(7L, false);
        verify(channel, never()).basicNack(anyLong(), anyBoolean(), anyBoolean());
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    @Test
    void fallbackRequeuesWhileCircuitOpen() throws Exception {
        registry.circuitBreaker("report-export").transitionToOpenState();
        ProgressReportMessage message =
                ProgressReportMessage.builder().classId(UUID.randomUUID()).build();

        exporter.exportFallback(message, channel, 7L, new IllegalStateException("smtp down"));

        verify(channel).basicNack(7L, false, true);
        verify(channel, never()).basicReject(anyLong(), anyBoolean());
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }
}
