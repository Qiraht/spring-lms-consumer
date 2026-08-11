package com.qiraht.spring_lms_consumer.service;

import com.qiraht.spring_lms_consumer.config.RabbitMQConfig;
import com.qiraht.spring_lms_consumer.dto.CsvFile;
import com.qiraht.spring_lms_consumer.dto.ProgressReport;
import com.qiraht.spring_lms_consumer.dto.ProgressReportMessage;
import com.rabbitmq.client.Channel;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProgressReportConsumer {

    private final ProgressReportService reportService;
    private final CsvService csvService;
    private final MailService mailService;

    @RabbitListener(queues = RabbitMQConfig.QUEUE, ackMode = "MANUAL")
    @CircuitBreaker(name = "report-export", fallbackMethod = "processFallback")
    public void process(
            ProgressReportMessage message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag)
            throws IOException {
        if (message == null || message.getClassId() == null || !StringUtils.hasText(message.getRecipientEmail())) {
            throw new IllegalArgumentException("Invalid progress report message");
        }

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

    public void processFallback(ProgressReportMessage message, Channel channel, long deliveryTag, Throwable throwable)
            throws IOException {
        log.error(
                "Export failed for class {}, sending to DLQ",
                message != null ? message.getClassId() : "unknown",
                throwable);
        channel.basicReject(deliveryTag, false);
    }
}
