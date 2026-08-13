package com.qiraht.spring_lms_consumer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.qiraht.spring_lms_consumer.dto.ProgressReportMessage;
import com.rabbitmq.client.Channel;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ActiveProfiles("test")
@SpringBootTest(
        properties = {
            "spring.rabbitmq.listener.simple.auto-startup=false",
            "resilience4j.circuitbreaker.instances.report-export.sliding-window-size=2",
            "resilience4j.circuitbreaker.instances.report-export.minimum-number-of-calls=2",
            "resilience4j.circuitbreaker.instances.report-export.failure-rate-threshold=50",
            "resilience4j.circuitbreaker.instances.report-export.wait-duration-in-open-state=5s",
            "resilience4j.circuitbreaker.instances.report-export.permitted-number-of-calls-in-half-open-state=1"
        })
class ProgressReportExporterCircuitBreakerTest {

    @Autowired
    private ProgressReportExporter exporter;

    @Autowired
    private CircuitBreakerRegistry registry;

    @MockitoBean
    private ProgressReportService reportService;

    @Test
    void rejectsToDlqWhileClosedThenRequeuesOnceOpen() throws Exception {
        when(reportService.buildReport(any(UUID.class))).thenThrow(new IllegalStateException("smtp down"));
        Channel channel = mock(Channel.class);
        ProgressReportMessage message = ProgressReportMessage.builder()
                .classId(UUID.randomUUID())
                .recipientEmail("ada@example.com")
                .build();

        CircuitBreaker breaker = registry.circuitBreaker("report-export");
        long tag = 0L;
        while (breaker.getState() != CircuitBreaker.State.OPEN && tag < 20) {
            exporter.exportReportAndSend(message, channel, tag++);
        }

        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(tag).isGreaterThan(0);

        exporter.exportReportAndSend(message, channel, 99L);

        verify(channel, atLeastOnce()).basicReject(anyLong(), eq(false));
        verify(channel).basicNack(99L, false, true);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }
}
