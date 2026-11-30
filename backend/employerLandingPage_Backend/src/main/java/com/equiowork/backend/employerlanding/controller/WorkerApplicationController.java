package com.equiowork.backend.employerlanding.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.equiowork.backend.employerlanding.dto.ApplicantResponse;
import com.equiowork.backend.employerlanding.dto.ApplicantSubmitRequest;
import com.equiowork.backend.employerlanding.security.EmployerPrincipal;
import com.equiowork.backend.employerlanding.service.JobApplicationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/jobs/{jobId}/applications")
public class WorkerApplicationController {

    private final JobApplicationService jobApplicationService;

    public WorkerApplicationController(JobApplicationService jobApplicationService) {
        this.jobApplicationService = jobApplicationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicantResponse apply(
        @AuthenticationPrincipal EmployerPrincipal employee,
        @PathVariable Long jobId,
        @Valid @RequestBody ApplicantSubmitRequest request
    ) {
        return jobApplicationService.apply(employee.accountId(), jobId, request);
    }
}
