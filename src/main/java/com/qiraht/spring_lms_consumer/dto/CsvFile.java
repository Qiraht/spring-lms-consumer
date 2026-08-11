package com.qiraht.spring_lms_consumer.dto;

import java.nio.charset.StandardCharsets;

public record CsvFile(String filename, byte[] content) {
    public CsvFile(String filename, String content) {
        this(filename, content.getBytes(StandardCharsets.UTF_8));
    }
}
