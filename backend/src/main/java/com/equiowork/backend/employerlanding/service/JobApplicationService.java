package com.equiowork.backend.employerlanding.service;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.equiowork.backend.employerlanding.dto.ApplicantResponse;
import com.equiowork.backend.employerlanding.dto.ApplicantStatusRequest;
import com.equiowork.backend.employerlanding.dto.ApplicantSubmitRequest;
import com.equiowork.backend.employerlanding.model.ApplicationStatus;
import com.equiowork.backend.employerlanding.model.JobStatus;
import com.equiowork.backend.model.Account;
import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.JobApplication;
import com.equiowork.backend.model.JobPosting;
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.JobApplicationRepository;
import com.equiowork.backend.repository.JobPostingRepository;

@Service
public class JobApplicationService {

    private final JobPostingRepository jobRepository;
    private final JobApplicationRepository applicationRepository;
    private final AccountRepository accountRepository;
    private final EmployerJobService employerJobService;

    public JobApplicationService(
        JobPostingRepository jobRepository,
        JobApplicationRepository applicationRepository,
        AccountRepository accountRepository,
        EmployerJobService employerJobService
    ) {
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.accountRepository = accountRepository;
        this.employerJobService = employerJobService;
    }

    @Transactional
    public ApplicantResponse apply(Long employeeId, Long jobId, ApplicantSubmitRequest request) {
        JobPosting job = jobRepository.findForUpdateById(jobId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job posting not found."));
        if (job.getStatus() != JobStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This job is no longer accepting applications.");
        }
        if (applicationRepository.existsByJob_IdAndEmployee_Id(jobId, employeeId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied to this job.");
        }

        Account account = accountRepository.findById(employeeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Employee account not found."));
        if (!(account instanceof Employee employee)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only employee accounts can apply to jobs.");
        }

        JobApplication application = new JobApplication();
        application.setJob(job);
        application.setEmployee(employee);
        application.setExperience(request.experience());
        application.setNote(request.note());
        application.setStatus(JobApplication.Status.PENDING);
        application.setAppliedAt(Instant.now());
        JobApplication saved = applicationRepository.save(application);
        List<JobApplication> queue = applicationRepository.findByJob_IdOrderByAppliedAtAscIdAsc(jobId).stream()
            .filter(item -> item.getStatus() != JobApplication.Status.CANCELLED)
            .toList();
        int queuePosition = queue.indexOf(saved) + 1;
        return employerJobService.toApplicantResponse(saved, queuePosition);
    }

    @Transactional
    public ApplicantResponse updateStatus(
        Long employerId,
        Long jobId,
        Long applicationId,
        ApplicantStatusRequest request
    ) {
        if (request.status() != ApplicationStatus.ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Applicants can only be accepted from this action.");
        }

        JobPosting job = jobRepository.findForUpdateByIdAndEmployerId(jobId, employerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job posting not found."));
        JobApplication application = applicationRepository.findByIdAndJob_Id(applicationId, jobId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Applicant not found."));
        if (application.getStatus() == JobApplication.Status.ACCEPTED) {
            List<JobApplication> current = applicationRepository.findByJob_IdOrderByAppliedAtAscIdAsc(jobId).stream()
                .filter(item -> item.getStatus() != JobApplication.Status.CANCELLED)
                .toList();
            int position = current.indexOf(application) + 1;
            return employerJobService.toApplicantResponse(application, position);
        }

        List<JobApplication> queue = applicationRepository.findByJob_IdOrderByAppliedAtAscIdAsc(jobId).stream()
            .filter(item -> item.getStatus() != JobApplication.Status.CANCELLED)
            .toList();
        JobApplication firstPending = queue.stream()
            .filter(item -> item.getStatus() == JobApplication.Status.PENDING
                || item.getStatus() == JobApplication.Status.APPLIED)
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "There are no pending applicants."));
        if (!firstPending.getId().equals(applicationId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "FCFS is enabled. Accept the earliest pending applicant first."
            );
        }

        application.setStatus(JobApplication.Status.ACCEPTED);
        application.setAcceptedAt(Instant.now());
        application.setAgreedPayAmount(job.getPayAmount());
        int position = queue.indexOf(application) + 1;
        return employerJobService.toApplicantResponse(application, position);
    }
}
