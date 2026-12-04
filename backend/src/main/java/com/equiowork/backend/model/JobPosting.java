package com.equiowork.backend.model;

import java.math.BigDecimal;
import java.time.Instant;

import com.equiowork.backend.employerlanding.model.JobStatus;
import com.equiowork.backend.employerlanding.model.PayPeriod;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class JobPosting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 4000)
    private String description;

    private String category;
    private String location;
    private String employmentType;
    private double rateAmount;
    private String rateUnit;
    private String startSchedule;
    private boolean open = true;
    private Instant createdAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employer_id")
    private Employer employer;

    @Column(precision = 12, scale = 2)
    private BigDecimal payAmount;

    @Column(length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private PayPeriod payPeriod;

    @Column(length = 32)
    private String workType;

    @Column(length = 80)
    private String classification;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private JobStatus status = JobStatus.ACTIVE;

    private Instant postedAt;
    private Instant archivedAt;
    private int wageGuidelineVersion;
    @Column(precision = 12, scale = 2)
    private BigDecimal guidelineMinimum;
    @Column(length = 80)
    private String sourceLabel;
    @Column(length = 32)
    private String validationStatus = "NOT_CHECKED";

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getEmploymentType() { return employmentType; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
    public double getRateAmount() { return rateAmount; }
    public void setRateAmount(double rateAmount) { this.rateAmount = rateAmount; }
    public String getRateUnit() { return rateUnit; }
    public void setRateUnit(String rateUnit) { this.rateUnit = rateUnit; }
    public String getStartSchedule() { return startSchedule; }
    public void setStartSchedule(String startSchedule) { this.startSchedule = startSchedule; }
    public boolean isOpen() { return open; }
    public void setOpen(boolean open) {
        this.open = open;
        this.status = open ? JobStatus.ACTIVE : JobStatus.ARCHIVED;
    }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Employer getEmployer() { return employer; }
    public void setEmployer(Employer employer) { this.employer = employer; }
    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }
    public BigDecimal getPayAmount() { return payAmount; }
    public void setPayAmount(BigDecimal payAmount) { this.payAmount = payAmount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public PayPeriod getPayPeriod() { return payPeriod; }
    public void setPayPeriod(PayPeriod payPeriod) { this.payPeriod = payPeriod; }
    public String getWorkType() { return workType; }
    public void setWorkType(String workType) { this.workType = workType; }
    public String getClassification() { return classification; }
    public void setClassification(String classification) { this.classification = classification; }
    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) {
        this.status = status;
        this.open = status == JobStatus.ACTIVE;
    }
    public Instant getPostedAt() { return postedAt; }
    public void setPostedAt(Instant postedAt) { this.postedAt = postedAt; }
    public Instant getArchivedAt() { return archivedAt; }
    public void setArchivedAt(Instant archivedAt) { this.archivedAt = archivedAt; }
    public int getWageGuidelineVersion() { return wageGuidelineVersion; }
    public void setWageGuidelineVersion(int wageGuidelineVersion) { this.wageGuidelineVersion = wageGuidelineVersion; }
    public BigDecimal getGuidelineMinimum() { return guidelineMinimum; }
    public void setGuidelineMinimum(BigDecimal guidelineMinimum) { this.guidelineMinimum = guidelineMinimum; }
    public String getSourceLabel() { return sourceLabel; }
    public void setSourceLabel(String sourceLabel) { this.sourceLabel = sourceLabel; }
    public String getValidationStatus() { return validationStatus; }
    public void setValidationStatus(String validationStatus) { this.validationStatus = validationStatus; }
}
