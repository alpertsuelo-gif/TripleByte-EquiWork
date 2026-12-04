package com.equiowork.backend.employerlanding.dto;

import java.math.BigDecimal;
import java.util.List;

public record JobApplicantsResponse(
    Long jobId,
    String jobTitle,
    String location,
    List<ApplicantResponse> applicants,
    BigDecimal guidelineMinimum,
    int wageGuidelineVersion,
    String sourceLabel,
    String validationStatus,
    String guidelineDisclaimer
) {
}
