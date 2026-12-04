package com.equiowork.backend.employerlanding.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.equiowork.backend.employerlanding.model.ApplicationStatus;

public record ApplicantResponse(
    Long id,
    Long jobId,
    Long employeeId,
    String name,
    String location,
    String experience,
    String note,
    ApplicationStatus status,
    Instant appliedAt,
    Instant acceptedAt,
    int queuePosition,
    BigDecimal agreedPayAmount
) {
}
