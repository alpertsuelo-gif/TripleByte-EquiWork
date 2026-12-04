package com.equiowork.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.equiowork.backend.employerlanding.service.WageGuidelineService;
import com.equiowork.backend.model.DigitalRecordSnapshot;
import com.equiowork.backend.model.JobApplication;
import com.equiowork.backend.model.JobPosting;

public class JobApplicationResponse {

    private final Long id;
    private final Long jobId;
    private final String jobTitle;
    private final String jobDescription;
    private final String jobLocation;
    private final String jobWorkType;
    private final String jobClassification;
    private final BigDecimal jobPayAmount;
    private final String jobPayUnit;
    private final String jobCurrency;
    private final String jobPostingStatus;
    private final Instant jobPostedAt;
    private final Instant jobArchivedAt;
    private final String companyName;
    private final String employerName;
    private final String status;
    private final String coverNote;
    private final Instant appliedAt;
    private final int queuePosition;
    private final boolean digitalRecord;
    private final BigDecimal guidelineMinimum;
    private final int guidelineVersion;
    private final String sourceLabel;
    private final String validationStatus;
    private final String guidelineDisclaimer;
    private final Instant acceptedAt;
    private final Instant cancelledAt;
    private final Instant completedAt;
    private final BigDecimal agreedPayAmount;
    private final Instant arrivedAt;
    private final Instant noShowAt;
    private final Instant cancelledAfterArrivalAt;
    private final BigDecimal cancellationCompensationAmount;
    private final Integer employeeReviewRating;
    private final String employeeReviewComment;
    private final Instant employeeReviewedAt;
    private final Integer employerReviewRating;
    private final String employerReviewComment;
    private final Instant employerReviewedAt;

    public JobApplicationResponse(JobApplication application, int queuePosition) {
        this.id = application.getId();
        JobPosting job = application.getJob();
        DigitalRecordSnapshot snapshot = application.getDigitalRecord();
        if (job == null && snapshot == null) {
            throw new IllegalStateException("Application is not attached to a job or digital record.");
        }

        Long recordJobId;
        String recordJobTitle;
        String recordJobDescription;
        String recordJobLocation;
        String recordJobWorkType;
        String recordJobClassification;
        BigDecimal recordJobPayAmount;
        String recordJobPayUnit;
        String recordJobCurrency;
        String recordPostingStatus;
        Instant recordPostedAt;
        Instant recordArchivedAt;
        String recordCompanyName;
        String recordEmployerName;
        BigDecimal recordGuidelineMinimum;
        int recordGuidelineVersion;
        String recordSourceLabel;
        String recordValidationStatus;

        if (job != null) {
            recordJobId = job.getId();
            recordJobTitle = job.getTitle();
            recordJobDescription = job.getDescription();
            recordJobLocation = job.getLocation();
            recordJobWorkType = job.getWorkType() == null ? job.getEmploymentType() : job.getWorkType();
            recordJobClassification = job.getClassification() == null ? job.getCategory() : job.getClassification();
            recordJobPayAmount = job.getPayAmount() == null
                ? BigDecimal.valueOf(job.getRateAmount())
                : job.getPayAmount();
            recordJobPayUnit = job.getPayPeriod() == null
                ? job.getRateUnit()
                : switch (job.getPayPeriod()) {
                    case HOURLY -> "hour";
                    case DAILY -> "day";
                    case PER_JOB -> "job";
                };
            recordJobCurrency = job.getCurrency();
            recordPostingStatus = job.getStatus() == null ? null : job.getStatus().name();
            recordPostedAt = job.getPostedAt() == null ? job.getCreatedAt() : job.getPostedAt();
            recordArchivedAt = job.getArchivedAt();
            var company = job.getCompany() != null
                ? job.getCompany()
                : job.getEmployer() == null ? null : job.getEmployer().getCompany();
            recordCompanyName = company == null ? null : company.getName();
            var employer = job.getEmployer() != null
                ? job.getEmployer()
                : company == null ? null : company.getOwner();
            recordEmployerName = employer == null
                ? "Employer"
                : String.join(
                    " ",
                    employer.getFirstName() == null ? "" : employer.getFirstName(),
                    employer.getLastName() == null ? "" : employer.getLastName()
                ).trim();
            recordGuidelineMinimum = job.getGuidelineMinimum();
            recordGuidelineVersion = job.getWageGuidelineVersion();
            recordSourceLabel = job.getSourceLabel();
            recordValidationStatus = job.getValidationStatus() == null ? "NOT_CHECKED" : job.getValidationStatus();
        } else {
            recordJobId = snapshot.getSourceJobId();
            recordJobTitle = snapshot.getTitle();
            recordJobDescription = snapshot.getDescription();
            recordJobLocation = snapshot.getLocation();
            recordJobWorkType = snapshot.getWorkType() == null
                ? snapshot.getEmploymentType()
                : snapshot.getWorkType();
            recordJobClassification = snapshot.getClassification() == null
                ? snapshot.getCategory()
                : snapshot.getClassification();
            recordJobPayAmount = snapshot.getPayAmount() == null
                ? BigDecimal.valueOf(snapshot.getRateAmount())
                : snapshot.getPayAmount();
            recordJobPayUnit = snapshot.getPayPeriod() == null
                ? snapshot.getRateUnit()
                : switch (snapshot.getPayPeriod()) {
                    case HOURLY -> "hour";
                    case DAILY -> "day";
                    case PER_JOB -> "job";
                };
            recordJobCurrency = snapshot.getCurrency();
            recordPostingStatus = snapshot.getPostingStatus() == null ? null : snapshot.getPostingStatus().name();
            recordPostedAt = snapshot.getPostedAt();
            recordArchivedAt = snapshot.getArchivedAt();
            recordCompanyName = snapshot.getCompanyName();
            recordEmployerName = snapshot.getEmployerName() == null || snapshot.getEmployerName().isBlank()
                ? "Employer"
                : snapshot.getEmployerName();
            recordGuidelineMinimum = snapshot.getGuidelineMinimum();
            recordGuidelineVersion = snapshot.getWageGuidelineVersion();
            recordSourceLabel = snapshot.getSourceLabel();
            recordValidationStatus = snapshot.getValidationStatus() == null
                ? "NOT_CHECKED"
                : snapshot.getValidationStatus();
        }

        this.jobId = recordJobId;
        this.jobTitle = recordJobTitle;
        this.jobDescription = recordJobDescription;
        this.jobLocation = recordJobLocation;
        this.jobWorkType = recordJobWorkType;
        this.jobClassification = recordJobClassification;
        this.jobPayAmount = recordJobPayAmount;
        this.jobPayUnit = recordJobPayUnit;
        this.jobCurrency = recordJobCurrency;
        this.jobPostingStatus = recordPostingStatus;
        this.jobPostedAt = recordPostedAt;
        this.jobArchivedAt = recordArchivedAt;
        this.companyName = recordCompanyName;
        this.employerName = recordEmployerName;
        this.status = application.getStatus().name();
        this.coverNote = application.getCoverNote();
        this.appliedAt = application.getAppliedAt();
        this.queuePosition = queuePosition;
        this.digitalRecord = snapshot != null;
        this.guidelineMinimum = recordGuidelineMinimum;
        this.guidelineVersion = recordGuidelineVersion;
        this.sourceLabel = recordSourceLabel;
        this.validationStatus = recordValidationStatus;
        this.guidelineDisclaimer = WageGuidelineService.DISCLAIMER;
        this.acceptedAt = application.getAcceptedAt();
        this.cancelledAt = application.getCancelledAt();
        this.completedAt = application.getCompletedAt();
        this.agreedPayAmount = application.getAgreedPayAmount();
        this.arrivedAt = application.getArrivedAt();
        this.noShowAt = application.getNoShowAt();
        this.cancelledAfterArrivalAt = application.getCancelledAfterArrivalAt();
        this.cancellationCompensationAmount = application.getCancellationCompensationAmount();
        this.employeeReviewRating = application.getEmployeeReviewRating();
        this.employeeReviewComment = application.getEmployeeReviewComment();
        this.employeeReviewedAt = application.getEmployeeReviewedAt();
        this.employerReviewRating = application.getEmployerReviewRating();
        this.employerReviewComment = application.getEmployerReviewComment();
        this.employerReviewedAt = application.getEmployerReviewedAt();
    }

    public Long getId() { return id; }
    public Long getJobId() { return jobId; }
    public String getJobTitle() { return jobTitle; }
    public String getJobDescription() { return jobDescription; }
    public String getJobLocation() { return jobLocation; }
    public String getJobWorkType() { return jobWorkType; }
    public String getJobClassification() { return jobClassification; }
    public BigDecimal getJobPayAmount() { return jobPayAmount; }
    public String getJobPayUnit() { return jobPayUnit; }
    public String getJobCurrency() { return jobCurrency; }
    public String getJobPostingStatus() { return jobPostingStatus; }
    public Instant getJobPostedAt() { return jobPostedAt; }
    public Instant getJobArchivedAt() { return jobArchivedAt; }
    public String getCompanyName() { return companyName; }
    public String getEmployerName() { return employerName; }
    public String getStatus() { return status; }
    public String getCoverNote() { return coverNote; }
    public Instant getAppliedAt() { return appliedAt; }
    public int getQueuePosition() { return queuePosition; }
    public boolean getDigitalRecord() { return digitalRecord; }
    public BigDecimal getGuidelineMinimum() { return guidelineMinimum; }
    public int getGuidelineVersion() { return guidelineVersion; }
    public String getSourceLabel() { return sourceLabel; }
    public String getValidationStatus() { return validationStatus; }
    public String getGuidelineDisclaimer() { return guidelineDisclaimer; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public Instant getCancelledAt() { return cancelledAt; }
    public Instant getCompletedAt() { return completedAt; }
    public BigDecimal getAgreedPayAmount() { return agreedPayAmount; }
    public Instant getArrivedAt() { return arrivedAt; }
    public Instant getNoShowAt() { return noShowAt; }
    public Instant getCancelledAfterArrivalAt() { return cancelledAfterArrivalAt; }
    public BigDecimal getCancellationCompensationAmount() { return cancellationCompensationAmount; }
    public Integer getEmployeeReviewRating() { return employeeReviewRating; }
    public String getEmployeeReviewComment() { return employeeReviewComment; }
    public Instant getEmployeeReviewedAt() { return employeeReviewedAt; }
    public Integer getEmployerReviewRating() { return employerReviewRating; }
    public String getEmployerReviewComment() { return employerReviewComment; }
    public Instant getEmployerReviewedAt() { return employerReviewedAt; }
}
