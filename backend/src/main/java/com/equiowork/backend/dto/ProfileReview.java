package com.equiowork.backend.dto;

import java.time.Instant;

public record ProfileReview(
    Long applicationId,
    String jobTitle,
    String reviewerName,
    int rating,
    String comment,
    Instant reviewedAt
) {
}
