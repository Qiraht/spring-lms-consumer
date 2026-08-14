package com.qiraht.spring_lms_consumer.config;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class DlqDepthMetrics {

    public static final String METRIC_NAME = "rabbitmq.queue.messages";

    private final RabbitAdmin rabbitAdmin;

    @Bean
    public MeterBinder dlqDepthMeterBinder() {
        return registry -> Gauge.builder(
                        METRIC_NAME, (Supplier<Number>) this::queueDepth, s -> s.get().doubleValue())
                .description("Depth of the progress.report.export.dlq dead-letter queue")
                .tag("queue", RabbitMQConfig.DLQ)
                .register(registry);
    }

    Number queueDepth() {
        try {
            var info = rabbitAdmin.getQueueInfo(RabbitMQConfig.DLQ);
            return info != null ? info.getMessageCount() : 0;
        } catch (Exception e) {
            log.debug("Unable to read DLQ depth for {}", RabbitMQConfig.DLQ, e);
            return -1;
        }
    }
}
