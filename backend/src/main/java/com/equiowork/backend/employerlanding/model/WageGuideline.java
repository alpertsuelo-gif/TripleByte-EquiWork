package com.equiowork.backend.employerlanding.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "wage_guidelines",
    uniqueConstraints = @UniqueConstraint(name = "uk_guideline_scope", columnNames = {"classification", "pay_period", "currency"}))
public class WageGuideline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String classification;

    @Enumerated(EnumType.STRING)
    @Column(name = "pay_period", nullable = false, length = 16)
    private PayPeriod payPeriod;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal minimumAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false, length = 80)
    private String sourceLabel;

    protected WageGuideline() {
    }

    public WageGuideline(String classification, PayPeriod payPeriod, BigDecimal minimumAmount,
                         String currency, int version, String sourceLabel) {
        this.classification = classification;
        this.payPeriod = payPeriod;
        this.minimumAmount = minimumAmount;
        this.currency = currency;
        this.version = version;
        this.sourceLabel = sourceLabel;
    }

    public Long getId() { return id; }
    public String getClassification() { return classification; }
    public PayPeriod getPayPeriod() { return payPeriod; }
    public BigDecimal getMinimumAmount() { return minimumAmount; }
    public String getCurrency() { return currency; }
    public int getVersion() { return version; }
    public String getSourceLabel() { return sourceLabel; }
}
