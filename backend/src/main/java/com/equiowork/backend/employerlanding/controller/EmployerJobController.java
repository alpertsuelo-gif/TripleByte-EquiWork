package com.equiowork.backend.employerlanding.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.equiowork.backend.employerlanding.dto.ApplicantResponse;
import com.equiowork.backend.employerlanding.dto.ApplicantStatusRequest;
import com.equiowork.backend.employerlanding.dto.JobApplicantsResponse;
import com.equiowork.backend.employerlanding.dto.JobPageResponse;
import com.equiowork.backend.employerlanding.dto.JobRequest;
import com.equiowork.backend.employerlanding.dto.JobResponse;
import com.equiowork.backend.employerlanding.dto.JobStatusUpdateRequest;
import com.equiowork.backend.employerlanding.dto.ReviewRequest;
import com.equiowork.backend.employerlanding.dto.WageCheckRequest;
import com.equiowork.backend.employerlanding.dto.WageCheckResponse;
import com.equiowork.backend.employerlanding.model.JobStatus;
import com.equiowork.backend.security.AuthenticatedAccount;
import com.equiowork.backend.employerlanding.service.EmployerJobService;
import com.equiowork.backend.employerlanding.service.JobApplicationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/employer")
public class EmployerJobController {

    private final EmployerJobService employerJobService;
    private final JobApplicationService jobApplicationService;

    public EmployerJobController(
        EmployerJobService employerJobService,
        JobApplicationService jobApplicationService
    ) {
        this.employerJobService = employerJobService;
        this.jobApplicationService = jobApplicationService;
    }

    @GetMapping("/jobs")
    public JobPageResponse listJobs(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @RequestParam(required = false) JobStatus status,
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String location,
        @RequestParam(required = false) String workType,
        @RequestParam(required = false) String classification,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "100") int size
    ) {
        return employerJobService.listJobs(
            employer.accountId(), status, q, location, workType, classification, page, size
        );
    }

    @PostMapping("/wage-check")
    public WageCheckResponse checkWage(@Valid @RequestBody WageCheckRequest request) {
        return employerJobService.checkWage(request);
    }

    @PostMapping("/jobs")
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse publishJob(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @Valid @RequestBody JobRequest request
    ) {
        return employerJobService.publish(employer.accountId(), request);
    }

    @PatchMapping("/jobs/{jobId}")
    public JobResponse updateJobStatus(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @PathVariable Long jobId,
        @Valid @RequestBody JobStatusUpdateRequest request
    ) {
        return employerJobService.updateStatus(employer.accountId(), jobId, request.status());
    }

    @DeleteMapping("/jobs/{jobId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteJob(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @PathVariable Long jobId
    ) {
        employerJobService.deleteArchivedJob(employer.accountId(), jobId);
    }

    @GetMapping("/jobs/{jobId}/applicants")
    public JobApplicantsResponse listJobApplicants(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @PathVariable Long jobId
    ) {
        return employerJobService.listApplicants(employer.accountId(), jobId);
    }

    @GetMapping("/applicants")
    public List<JobApplicantsResponse> listAllApplicants(
        @AuthenticationPrincipal AuthenticatedAccount employer
    ) {
        return employerJobService.listAllApplicants(employer.accountId());
    }

    @PatchMapping("/jobs/{jobId}/applicants/{applicationId}")
    public ApplicantResponse updateApplicantStatus(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @PathVariable Long jobId,
        @PathVariable Long applicationId,
        @Valid @RequestBody ApplicantStatusRequest request
    ) {
        return jobApplicationService.updateStatus(
            employer.accountId(), jobId, applicationId, request
        );
    }

    @PostMapping("/jobs/{jobId}/applicants/{applicationId}/arrival")
    public ApplicantResponse confirmArrival(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @PathVariable Long jobId,
        @PathVariable Long applicationId
    ) {
        return jobApplicationService.confirmArrival(employer.accountId(), jobId, applicationId);
    }

    @PostMapping("/jobs/{jobId}/applicants/{applicationId}/cancel-after-arrival")
    public ApplicantResponse cancelAfterArrival(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @PathVariable Long jobId,
        @PathVariable Long applicationId
    ) {
        return jobApplicationService.cancelAfterArrival(employer.accountId(), jobId, applicationId);
    }

    @PostMapping("/jobs/{jobId}/applicants/{applicationId}/no-show")
    public ApplicantResponse markNoShow(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @PathVariable Long jobId,
        @PathVariable Long applicationId
    ) {
        return jobApplicationService.markNoShow(employer.accountId(), jobId, applicationId);
    }

    @PostMapping("/jobs/{jobId}/applicants/{applicationId}/complete")
    public ApplicantResponse markCompleted(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @PathVariable Long jobId,
        @PathVariable Long applicationId
    ) {
        return jobApplicationService.markCompleted(employer.accountId(), jobId, applicationId);
    }

    @PostMapping("/applications/{applicationId}/review")
    public ApplicantResponse reviewEmployee(
        @AuthenticationPrincipal AuthenticatedAccount employer,
        @PathVariable Long applicationId,
        @Valid @RequestBody ReviewRequest request
    ) {
        return jobApplicationService.reviewEmployee(employer.accountId(), applicationId, request);
    }
}
