package com.equiowork.backend.employerlanding.dto;

import java.math.BigDecimal;

import com.equiowork.backend.employerlanding.model.PayPeriod;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WageCheckRequest(
    @NotBlank @Size(max = 180) String location,
    @NotBlank @Size(max = 80) String classification,
    @NotNull @DecimalMin("0.01") BigDecimal payAmount,
    @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
    @NotNull PayPeriod payPeriod
) {
}
