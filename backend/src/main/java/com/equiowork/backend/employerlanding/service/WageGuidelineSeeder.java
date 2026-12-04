package com.equiowork.backend.employerlanding.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.equiowork.backend.employerlanding.model.PayPeriod;
import com.equiowork.backend.employerlanding.model.WageGuideline;
import com.equiowork.backend.employerlanding.repository.WageGuidelineRepository;

@Component
public class WageGuidelineSeeder implements ApplicationRunner {

    private static final String SOURCE = "EquiWork demo guideline";
    private static final List<String> CLASSIFICATIONS = List.of(
        "Construction & Trades",
        "Logistics & Delivery",
        "Hospitality & Food",
        "Household & Care",
        "Retail & Service"
    );

    private final WageGuidelineRepository guidelineRepository;

    public WageGuidelineSeeder(WageGuidelineRepository guidelineRepository) {
        this.guidelineRepository = guidelineRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (guidelineRepository.count() > 0) {
            return;
        }

        List<WageGuideline> guidelines = new ArrayList<>();
        for (String classification : CLASSIFICATIONS) {
            guidelines.add(rule(classification, PayPeriod.HOURLY, "70.00"));
            guidelines.add(rule(classification, PayPeriod.DAILY, "560.00"));
            guidelines.add(rule(classification, PayPeriod.PER_JOB, "500.00"));
        }
        guidelineRepository.saveAll(guidelines);
    }

    private WageGuideline rule(String classification, PayPeriod period, String minimum) {
        return new WageGuideline(
            classification,
            period,
            new BigDecimal(minimum),
            "PHP",
            1,
            SOURCE
        );
    }
}
