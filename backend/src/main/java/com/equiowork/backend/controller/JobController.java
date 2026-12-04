package com.equiowork.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.equiowork.backend.dto.ApplyForJobRequest;
import com.equiowork.backend.dto.JobApplicationResponse;
import com.equiowork.backend.dto.JobPostingRequest;
import com.equiowork.backend.dto.JobResponse;
import com.equiowork.backend.employerlanding.dto.ApplicantResponse;
import com.equiowork.backend.employerlanding.dto.ReviewRequest;
import com.equiowork.backend.employerlanding.service.JobApplicationService;
import com.equiowork.backend.security.AuthenticatedAccount;
import com.equiowork.backend.service.JobService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class JobController {

    private final JobService jobService;
    private final JobApplicationService jobApplicationService;

    public JobController(JobService jobService, JobApplicationService jobApplicationService) {
        this.jobService = jobService;
        this.jobApplicationService = jobApplicationService;
    }

    @GetMapping("/jobs")
    public List<JobResponse> getJobs(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String location,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String employmentType,
        @RequestParam(required = false) Double minPay
    ) {
        return jobService.searchJobs(keyword, location, category, employmentType, minPay);
    }

    @PostMapping("/jobs")
    public ResponseEntity<JobResponse> createJob(
        Authentication authentication,
        @Valid @RequestBody JobPostingRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(jobService.createJob(authentication.getName(), request));
    }

    @GetMapping("/employee/saved-jobs")
    public List<JobResponse> getSavedJobs(Authentication authentication) {
        return jobService.getSavedJobs(authentication.getName());
    }

    @PostMapping("/employee/saved-jobs/{jobId}")
    public ResponseEntity<Void> saveJob(Authentication authentication, @PathVariable Long jobId) {
        jobService.saveJob(authentication.getName(), jobId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/employee/saved-jobs/{jobId}")
    public ResponseEntity<Void> removeSavedJob(Authentication authentication, @PathVariable Long jobId) {
        jobService.removeSavedJob(authentication.getName(), jobId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/employee/applications")
    public List<JobApplicationResponse> getApplications(Authentication authentication) {
        return jobService.getApplications(authentication.getName());
    }

    @PostMapping("/employee/applications/{jobId}")
    public ResponseEntity<JobApplicationResponse> apply(
        Authentication authentication,
        @PathVariable Long jobId,
        @Valid @RequestBody ApplyForJobRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(jobService.apply(authentication.getName(), jobId, request));
    }

    @DeleteMapping("/employee/applications/{jobId}")
    public ResponseEntity<Void> cancelApplication(Authentication authentication, @PathVariable Long jobId) {
        jobService.cancelApplication(authentication.getName(), jobId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/employee/applications/{applicationId}/review")
    public ApplicantResponse reviewEmployer(
        @AuthenticationPrincipal AuthenticatedAccount employee,
        @PathVariable Long applicationId,
        @Valid @RequestBody ReviewRequest request
    ) {
        return jobApplicationService.reviewEmployer(employee.accountId(), applicationId, request);
    }
}
