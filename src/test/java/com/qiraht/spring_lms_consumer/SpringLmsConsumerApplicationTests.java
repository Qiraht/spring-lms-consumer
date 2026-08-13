package com.qiraht.spring_lms_consumer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@SpringBootTest(properties = "spring.rabbitmq.listener.simple.auto-startup=false")
class SpringLmsConsumerApplicationTests {

    @Test
    void contextLoads() {}
}
