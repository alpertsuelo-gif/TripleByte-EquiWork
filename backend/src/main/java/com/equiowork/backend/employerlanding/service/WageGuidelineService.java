package com.equiowork.backend.employerlanding.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.equiowork.backend.employerlanding.dto.WageCheckResponse;
import com.equiowork.backend.employerlanding.model.PayPeriod;
import com.equiowork.backend.employerlanding.model.WageGuideline;
import com.equiowork.backend.employerlanding.repository.WageGuidelineRepository;

@Service
public class WageGuidelineService {

    public static final String DISCLAIMER =
        "Sample EquiWork guidelines for demonstration only; these are not official wage determinations.";

    private final WageGuidelineRepository guidelineRepository;

    public WageGuidelineService(WageGuidelineRepository guidelineRepository) {
        this.guidelineRepository = guidelineRepository;
    }

    public WageCheckResponse check(
        String classification,
        BigDecimal amount,
        String currency,
        PayPeriod payPeriod
    ) {
        String normalizedClassification = classification.strip();
        String normalizedCurrency = currency.strip().toUpperCase(Locale.ROOT);
        Optional<WageGuideline> guideline = guidelineRepository
            .findByClassificationIgnoreCaseAndPayPeriodAndCurrencyIgnoreCase(
                normalizedClassification,
                payPeriod,
                normalizedCurrency
            );

        if (guideline.isEmpty()) {
            return new WageCheckResponse(
                false, amount, null, normalizedCurrency, payPeriod, normalizedClassification, null,
                "No wage guideline is configured for this classification and pay period.",
                DISCLAIMER,
                null
            );
        }

        WageGuideline rule = guideline.get();
        boolean eligible = amount.compareTo(rule.getMinimumAmount()) >= 0;
        String message = eligible
            ? "The proposed pay meets the configured sample guideline."
            : "The proposed pay is below the configured sample minimum of "
                + rule.getMinimumAmount().toPlainString() + " " + normalizedCurrency + " per " + payPeriod.name() + ".";

        return new WageCheckResponse(
            eligible,
            amount,
            rule.getMinimumAmount(),
            normalizedCurrency,
            payPeriod,
            normalizedClassification,
            rule.getVersion(),
            message,
            DISCLAIMER,
            rule.getSourceLabel()
        );
    }
}
