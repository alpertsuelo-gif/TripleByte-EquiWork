package com.equiowork.backend.model;

import java.math.BigDecimal;
import java.time.Instant;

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
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "job_id"}))
public class JobApplication {

    public enum Status {
        APPLIED, PENDING, ACCEPTED, IN_PROGRESS, COMPLETED, NO_SHOW, CANCELLED, CANCELLED_AFTER_ARRIVAL
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id")
    private JobPosting job;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "digital_record_id")
    private DigitalRecordSnapshot digitalRecord;

    @Column(length = 2000)
    private String coverNote;

    @Column(length = 120)
    private String experience;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.APPLIED;

    @Column(nullable = false, updatable = false)
    private Instant appliedAt = Instant.now();

    private Instant acceptedAt;
    private Instant cancelledAt;
    private Instant completedAt;

    @Column(precision = 12, scale = 2)
    private BigDecimal agreedPayAmount;

    private Instant arrivedAt;
    private Instant noShowAt;
    private Instant cancelledAfterArrivalAt;

    @Column(precision = 12, scale = 2)
    private BigDecimal cancellationCompensationAmount;

    private Integer employeeReviewRating;

    @Column(length = 2000)
    private String employeeReviewComment;

    private Instant employeeReviewedAt;
    private Integer employerReviewRating;

    @Column(length = 2000)
    private String employerReviewComment;

    private Instant employerReviewedAt;

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; }
    public void setEmployee(Employee employee) { this.employee = employee; }
    public JobPosting getJob() { return job; }
    public void setJob(JobPosting job) { this.job = job; }
    public DigitalRecordSnapshot getDigitalRecord() { return digitalRecord; }
    public void setDigitalRecord(DigitalRecordSnapshot digitalRecord) { this.digitalRecord = digitalRecord; }
    public String getCoverNote() { return coverNote; }
    public void setCoverNote(String coverNote) { this.coverNote = coverNote; }
    public String getExperience() { return experience; }
    public void setExperience(String experience) { this.experience = experience; }
    public String getNote() { return coverNote; }
    public void setNote(String note) { this.coverNote = note; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Instant getAppliedAt() { return appliedAt; }
    public void setAppliedAt(Instant appliedAt) { this.appliedAt = appliedAt; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(Instant acceptedAt) { this.acceptedAt = acceptedAt; }
    public Instant getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(Instant cancelledAt) { this.cancelledAt = cancelledAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public BigDecimal getAgreedPayAmount() { return agreedPayAmount; }
    public void setAgreedPayAmount(BigDecimal agreedPayAmount) { this.agreedPayAmount = agreedPayAmount; }
    public Instant getArrivedAt() { return arrivedAt; }
    public void setArrivedAt(Instant arrivedAt) { this.arrivedAt = arrivedAt; }
    public Instant getNoShowAt() { return noShowAt; }
    public void setNoShowAt(Instant noShowAt) { this.noShowAt = noShowAt; }
    public Instant getCancelledAfterArrivalAt() { return cancelledAfterArrivalAt; }
    public void setCancelledAfterArrivalAt(Instant cancelledAfterArrivalAt) {
        this.cancelledAfterArrivalAt = cancelledAfterArrivalAt;
    }
    public BigDecimal getCancellationCompensationAmount() { return cancellationCompensationAmount; }
    public void setCancellationCompensationAmount(BigDecimal cancellationCompensationAmount) {
        this.cancellationCompensationAmount = cancellationCompensationAmount;
    }
    public Integer getEmployeeReviewRating() { return employeeReviewRating; }
    public void setEmployeeReviewRating(Integer employeeReviewRating) {
        this.employeeReviewRating = employeeReviewRating;
    }
    public String getEmployeeReviewComment() { return employeeReviewComment; }
    public void setEmployeeReviewComment(String employeeReviewComment) {
        this.employeeReviewComment = employeeReviewComment;
    }
    public Instant getEmployeeReviewedAt() { return employeeReviewedAt; }
    public void setEmployeeReviewedAt(Instant employeeReviewedAt) { this.employeeReviewedAt = employeeReviewedAt; }
    public Integer getEmployerReviewRating() { return employerReviewRating; }
    public void setEmployerReviewRating(Integer employerReviewRating) {
        this.employerReviewRating = employerReviewRating;
    }
    public String getEmployerReviewComment() { return employerReviewComment; }
    public void setEmployerReviewComment(String employerReviewComment) {
        this.employerReviewComment = employerReviewComment;
    }
    public Instant getEmployerReviewedAt() { return employerReviewedAt; }
    public void setEmployerReviewedAt(Instant employerReviewedAt) { this.employerReviewedAt = employerReviewedAt; }
}
