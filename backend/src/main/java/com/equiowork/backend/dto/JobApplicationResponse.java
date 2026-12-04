package com.equiowork.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.equiowork.backend.employerlanding.service.WageGuidelineService;
import com.equiowork.backend.model.JobApplication;

public class JobApplicationResponse {

    private final Long id;
    private final Long jobId;
    private final String jobTitle;
    private final String status;
    private final String coverNote;
    private final Instant appliedAt;
    private final int queuePosition;
    private final BigDecimal guidelineMinimum;
    private final int guidelineVersion;
    private final String sourceLabel;
    private final String validationStatus;
    private final String guidelineDisclaimer;
    private final Instant acceptedAt;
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
        this.jobId = application.getJob().getId();
        this.jobTitle = application.getJob().getTitle();
        this.status = application.getStatus().name();
        this.coverNote = application.getCoverNote();
        this.appliedAt = application.getAppliedAt();
        this.queuePosition = queuePosition;
        var job = application.getJob();
        this.guidelineMinimum = job.getGuidelineMinimum();
        this.guidelineVersion = job.getWageGuidelineVersion();
        this.sourceLabel = job.getSourceLabel();
        this.validationStatus = job.getValidationStatus() == null ? "NOT_CHECKED" : job.getValidationStatus();
        this.guidelineDisclaimer = WageGuidelineService.DISCLAIMER;
        this.acceptedAt = application.getAcceptedAt();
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
    public String getStatus() { return status; }
    public String getCoverNote() { return coverNote; }
    public Instant getAppliedAt() { return appliedAt; }
    public int getQueuePosition() { return queuePosition; }
    public BigDecimal getGuidelineMinimum() { return guidelineMinimum; }
    public int getGuidelineVersion() { return guidelineVersion; }
    public String getSourceLabel() { return sourceLabel; }
    public String getValidationStatus() { return validationStatus; }
    public String getGuidelineDisclaimer() { return guidelineDisclaimer; }
    public Instant getAcceptedAt() { return acceptedAt; }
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
