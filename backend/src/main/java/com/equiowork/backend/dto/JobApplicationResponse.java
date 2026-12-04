package com.equiowork.backend.dto;

import java.time.Instant;

import com.equiowork.backend.model.JobApplication;

public class JobApplicationResponse {

    private final Long id;
    private final Long jobId;
    private final String jobTitle;
    private final String status;
    private final String coverNote;
    private final Instant appliedAt;
    private final int queuePosition;

    public JobApplicationResponse(JobApplication application, int queuePosition) {
        this.id = application.getId();
        this.jobId = application.getJob().getId();
        this.jobTitle = application.getJob().getTitle();
        this.status = application.getStatus().name();
        this.coverNote = application.getCoverNote();
        this.appliedAt = application.getAppliedAt();
        this.queuePosition = queuePosition;
    }

    public Long getId() { return id; }
    public Long getJobId() { return jobId; }
    public String getJobTitle() { return jobTitle; }
    public String getStatus() { return status; }
    public String getCoverNote() { return coverNote; }
    public Instant getAppliedAt() { return appliedAt; }
    public int getQueuePosition() { return queuePosition; }
}
