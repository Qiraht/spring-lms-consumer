package com.qiraht.spring_lms_consumer.dto;

import java.util.List;

public record ProgressReport(String className, List<SummaryRow> summaries, List<DetailRow> details) {}
