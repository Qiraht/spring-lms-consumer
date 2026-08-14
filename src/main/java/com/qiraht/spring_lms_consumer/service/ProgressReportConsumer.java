package com.qiraht.spring_lms_consumer.service;

import com.qiraht.spring_lms_consumer.config.RabbitMQConfig;
import com.qiraht.spring_lms_consumer.dto.ProgressReportMessage;
import com.rabbitmq.client.Channel;
import java.io.IOException;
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

    private final ProgressReportExporter exporter;
    private final ReportIdempotencyGuard idempotencyGuard;

    @RabbitListener(queues = RabbitMQConfig.QUEUE, ackMode = "MANUAL")
    public void process(
            ProgressReportMessage message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag)
            throws IOException {
        if (message == null || message.getClassId() == null || !StringUtils.hasText(message.getRecipientEmail())) {
            throw new IllegalArgumentException("Invalid progress report message");
        }

        if (idempotencyGuard.isDuplicate(message)) {
            channel.basicAck(deliveryTag, false);
            log.info("Duplicate progress report message for class {}, acked and skipped", message.getClassId());
            return;
        }

        exporter.exportReportAndSend(message, channel, deliveryTag);
    }
}
