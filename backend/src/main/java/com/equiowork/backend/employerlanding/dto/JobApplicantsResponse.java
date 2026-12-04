package com.equiowork.backend.employerlanding.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.equiowork.backend.employerlanding.model.PayPeriod;

public record JobApplicantsResponse(
    Long jobId,
    String jobTitle,
    String location,
    List<ApplicantResponse> applicants,
    BigDecimal guidelineMinimum,
    int wageGuidelineVersion,
    String sourceLabel,
    String validationStatus,
    String guidelineDisclaimer,
    String jobDescription,
    BigDecimal payAmount,
    String currency,
    PayPeriod payPeriod,
    String workType,
    String classification,
    Instant postedAt,
    Instant archivedAt,
    boolean digitalRecord
) {
}
