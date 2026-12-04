package com.equiowork.backend.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public record ProfileReviewSummary(
    BigDecimal averageRating,
    long reviewCount,
    List<ProfileReview> reviews
) {
    public ProfileReviewSummary {
        averageRating = averageRating == null
            ? BigDecimal.ZERO.setScale(2)
            : averageRating.setScale(2, RoundingMode.HALF_UP);
        reviews = reviews == null ? List.of() : List.copyOf(reviews);
    }

    public static ProfileReviewSummary from(List<ProfileReview> reviews) {
        List<ProfileReview> submitted = reviews == null ? List.of() : List.copyOf(reviews);
        if (submitted.isEmpty()) {
            return new ProfileReviewSummary(BigDecimal.ZERO, 0, List.of());
        }
        BigDecimal total = submitted.stream()
            .map(review -> BigDecimal.valueOf(review.rating()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = total.divide(BigDecimal.valueOf(submitted.size()), 2, RoundingMode.HALF_UP);
        return new ProfileReviewSummary(average, submitted.size(), submitted);
    }
}
