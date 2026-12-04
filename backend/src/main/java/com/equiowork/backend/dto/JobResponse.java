package com.equiowork.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.equiowork.backend.model.JobPosting;

public class JobResponse {

    private final Long id;
    private final String jobCode;
    private final String title;
    private final String description;
    private final String category;
    private final String location;
    private final String employmentType;
    private final double rateAmount;
    private final String rateUnit;
    private final String startSchedule;
    private final String companyName;
    private final String providerPerson;
    private final Instant createdAt;
    private final boolean startsTomorrow;
    private final long postedDaysAgo;
    private final BigDecimal guidelineMinimum;
    private final int guidelineVersion;
    private final String sourceLabel;
    private final String validationStatus;
    private final String guidelineDisclaimer;
    private final String currency;

    public JobResponse(JobPosting job) {
        this.id = job.getId();
        this.jobCode = "EQ-" + job.getId() + "-PH";
        this.title = job.getTitle();
        this.description = job.getDescription();
        this.category = job.getClassification() == null ? job.getCategory() : job.getClassification();
        this.location = job.getLocation();
        this.employmentType = job.getWorkType() == null ? job.getEmploymentType() : job.getWorkType();
        this.currency = job.getCurrency();
        this.rateAmount = job.getPayAmount() == null ? job.getRateAmount() : job.getPayAmount().doubleValue();
        this.rateUnit = job.getPayPeriod() == null
            ? job.getRateUnit()
            : switch (job.getPayPeriod()) {
                case HOURLY -> "hour";
                case DAILY -> "day";
                case PER_JOB -> "job";
            };
        this.startSchedule = job.getStartSchedule();
        this.companyName = job.getCompany() != null
            ? job.getCompany().getName()
            : job.getEmployer() != null && job.getEmployer().getCompany() != null
                ? job.getEmployer().getCompany().getName()
                : "Verified Employer";
        var employer = job.getEmployer() != null
            ? job.getEmployer()
            : job.getCompany() == null ? null : job.getCompany().getOwner();
        this.providerPerson = employer == null
            ? "Verified Employer"
            : String.join(" ", safe(employer.getFirstName()), safe(employer.getLastName())).trim();
        this.createdAt = job.getCreatedAt();
        this.startsTomorrow = job.getStartSchedule() != null
            && job.getStartSchedule().toLowerCase().contains("tomorrow");
        this.postedDaysAgo = job.getCreatedAt() == null
            ? 0
            : Math.max(0, ChronoUnit.DAYS.between(job.getCreatedAt(), Instant.now()));
        this.guidelineMinimum = job.getGuidelineMinimum();
        this.guidelineVersion = job.getWageGuidelineVersion();
        this.sourceLabel = job.getSourceLabel();
        this.validationStatus = job.getValidationStatus() == null ? "NOT_CHECKED" : job.getValidationStatus();
        this.guidelineDisclaimer =
            com.equiowork.backend.employerlanding.service.WageGuidelineService.DISCLAIMER;
    }

    private static String safe(String value) { return value == null ? "" : value; }

    public Long getId() { return id; }
    public String getJobCode() { return jobCode; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getLocation() { return location; }
    public String getEmploymentType() { return employmentType; }
    public String getCurrency() { return currency; }
    public double getRateAmount() { return rateAmount; }
    public String getRateUnit() { return rateUnit; }
    public String getStartSchedule() { return startSchedule; }
    public String getCompanyName() { return companyName; }
    public String getProviderPerson() { return providerPerson; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isStartsTomorrow() { return startsTomorrow; }
    public long getPostedDaysAgo() { return postedDaysAgo; }
    public BigDecimal getGuidelineMinimum() { return guidelineMinimum; }
    public int getGuidelineVersion() { return guidelineVersion; }
    public String getSourceLabel() { return sourceLabel; }
    public String getValidationStatus() { return validationStatus; }
    public String getGuidelineDisclaimer() { return guidelineDisclaimer; }
}
