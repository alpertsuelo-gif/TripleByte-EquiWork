package com.equiowork.backend.employerlanding.dto;

import java.math.BigDecimal;

import com.equiowork.backend.employerlanding.model.PayPeriod;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record JobRequest(
    @NotBlank @Size(max = 120) String title,
    @NotBlank @Size(max = 180) String location,
    @NotNull @DecimalMin("0.01") BigDecimal payAmount,
    @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
    @NotNull PayPeriod payPeriod,
    @NotBlank @Size(max = 32) String workType,
    @NotBlank @Size(max = 80) String classification,
    @NotBlank @Size(max = 3000) String description
) {
}
