package com.equiowork.backend.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
import jakarta.persistence.Table;

@Entity
@Table(name = "digital_record_snapshots")
public class DigitalRecordSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long sourceJobId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employer_id", nullable = false)
    private Employer employer;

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
    private Instant createdAt;
    private String companyName;
    private String employerName;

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
    private JobStatus postingStatus;

    private Instant postedAt;
    private Instant archivedAt;
    private int wageGuidelineVersion;

    @Column(precision = 12, scale = 2)
    private BigDecimal guidelineMinimum;

    @Column(length = 80)
    private String sourceLabel;

    @Column(length = 32)
    private String validationStatus;

    @Column(nullable = false)
    private Instant recordedAt;

    protected DigitalRecordSnapshot() {
    }

    public DigitalRecordSnapshot(JobPosting job, Instant recordedAt) {
        this.sourceJobId = job.getId();
        this.employer = job.getEmployer();
        this.title = job.getTitle();
        this.description = job.getDescription();
        this.category = job.getCategory();
        this.location = job.getLocation();
        this.employmentType = job.getEmploymentType();
        this.rateAmount = job.getRateAmount();
        this.rateUnit = job.getRateUnit();
        this.startSchedule = job.getStartSchedule();
        this.createdAt = job.getCreatedAt();
        this.companyName = job.getCompany() != null
            ? job.getCompany().getName()
            : job.getEmployer().getCompany() == null ? null : job.getEmployer().getCompany().getName();
        this.employerName = Stream.of(job.getEmployer().getFirstName(), job.getEmployer().getLastName())
            .filter(part -> part != null && !part.isBlank())
            .collect(Collectors.joining(" "));
        this.payAmount = job.getPayAmount();
        this.currency = job.getCurrency();
        this.payPeriod = job.getPayPeriod();
        this.workType = job.getWorkType();
        this.classification = job.getClassification();
        this.postingStatus = job.getStatus();
        this.postedAt = job.getPostedAt() == null ? job.getCreatedAt() : job.getPostedAt();
        this.archivedAt = job.getArchivedAt();
        this.wageGuidelineVersion = job.getWageGuidelineVersion();
        this.guidelineMinimum = job.getGuidelineMinimum();
        this.sourceLabel = job.getSourceLabel();
        this.validationStatus = job.getValidationStatus();
        this.recordedAt = recordedAt;
    }

    public Long getId() { return id; }
    public Long getSourceJobId() { return sourceJobId; }
    public Employer getEmployer() { return employer; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getLocation() { return location; }
    public String getEmploymentType() { return employmentType; }
    public double getRateAmount() { return rateAmount; }
    public String getRateUnit() { return rateUnit; }
    public String getStartSchedule() { return startSchedule; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCompanyName() { return companyName; }
    public String getEmployerName() { return employerName; }
    public BigDecimal getPayAmount() { return payAmount; }
    public String getCurrency() { return currency; }
    public PayPeriod getPayPeriod() { return payPeriod; }
    public String getWorkType() { return workType; }
    public String getClassification() { return classification; }
    public JobStatus getPostingStatus() { return postingStatus; }
    public Instant getPostedAt() { return postedAt; }
    public Instant getArchivedAt() { return archivedAt; }
    public int getWageGuidelineVersion() { return wageGuidelineVersion; }
    public BigDecimal getGuidelineMinimum() { return guidelineMinimum; }
    public String getSourceLabel() { return sourceLabel; }
    public String getValidationStatus() { return validationStatus; }
    public Instant getRecordedAt() { return recordedAt; }
}
