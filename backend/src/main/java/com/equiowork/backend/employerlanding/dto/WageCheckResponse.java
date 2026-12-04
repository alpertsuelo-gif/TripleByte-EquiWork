package com.equiowork.backend.employerlanding.dto;

import java.math.BigDecimal;

import com.equiowork.backend.employerlanding.model.PayPeriod;

public record WageCheckResponse(
    boolean eligible,
    BigDecimal submittedAmount,
    BigDecimal minimumAmount,
    String currency,
    PayPeriod payPeriod,
    String classification,
    Integer guidelineVersion,
    String message,
    String disclaimer,
    String sourceLabel
) {
}
