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
    BigDecimal agreedPayAmount,
    BigDecimal guidelineMinimum,
    int wageGuidelineVersion,
    String sourceLabel,
    String validationStatus,
    String guidelineDisclaimer,
    Instant arrivedAt,
    Instant noShowAt,
    Instant cancelledAfterArrivalAt,
    BigDecimal cancellationCompensationAmount,
    Integer employeeReviewRating,
    String employeeReviewComment,
    Instant employeeReviewedAt,
    Integer employerReviewRating,
    String employerReviewComment,
    Instant employerReviewedAt,
    Instant cancelledAt,
    Instant completedAt
) {
}
