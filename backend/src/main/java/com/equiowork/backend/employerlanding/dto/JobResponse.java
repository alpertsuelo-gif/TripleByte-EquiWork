package com.equiowork.backend.employerlanding.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.equiowork.backend.employerlanding.model.JobStatus;
import com.equiowork.backend.employerlanding.model.PayPeriod;

public record JobResponse(
    Long id,
    String title,
    String location,
    BigDecimal payAmount,
    String currency,
    PayPeriod payPeriod,
    String workType,
    String classification,
    String description,
    JobStatus status,
    Instant postedAt,
    Instant archivedAt,
    long applicantsCount,
    int wageGuidelineVersion,
    BigDecimal guidelineMinimum,
    String sourceLabel,
    String validationStatus,
    String guidelineDisclaimer
) {
}
