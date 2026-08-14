package com.qiraht.spring_lms_consumer.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.qiraht.spring_lms_consumer.dto.ProgressReportMessage;
import com.rabbitmq.client.Channel;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProgressReportConsumerTest {

    private final ProgressReportExporter exporter = mock(ProgressReportExporter.class);
    private final Channel channel = mock(Channel.class);

    private final ProgressReportConsumer consumer =
            new ProgressReportConsumer(exporter, new ReportIdempotencyGuard(300000));

    @Test
    void invalidMessageThrowsBeforeReachingExporter() throws Exception {
        assertThatThrownBy(() -> consumer.process(null, channel, 1L)).isInstanceOf(IllegalArgumentException.class);
        verify(exporter, never())
                .exportReportAndSend(
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void validMessageDelegatesToExporter() throws Exception {
        ProgressReportMessage message = ProgressReportMessage.builder()
                .classId(UUID.randomUUID())
                .recipientEmail("ada@example.com")
                .build();

        consumer.process(message, channel, 2L);

        verify(exporter).exportReportAndSend(message, channel, 2L);
    }

    @Test
    void redeliveredMessageIsAckedAndSkippedWithoutReachingExporter() throws Exception {
        ProgressReportMessage message = ProgressReportMessage.builder()
                .classId(UUID.randomUUID())
                .recipientEmail("ada@example.com")
                .build();

        consumer.process(message, channel, 1L);
        consumer.process(message, channel, 2L);

        verify(channel).basicAck(2L, false);
        verify(exporter, times(1)).exportReportAndSend(any(), any(), anyLong());
    }
}
