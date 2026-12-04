package com.equiowork.backend.employerlanding.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equiowork.backend.employerlanding.model.PayPeriod;
import com.equiowork.backend.employerlanding.model.WageGuideline;

public interface WageGuidelineRepository extends JpaRepository<WageGuideline, Long> {
    Optional<WageGuideline> findByClassificationIgnoreCaseAndPayPeriodAndCurrencyIgnoreCase(
        String classification,
        PayPeriod payPeriod,
        String currency
    );
}
