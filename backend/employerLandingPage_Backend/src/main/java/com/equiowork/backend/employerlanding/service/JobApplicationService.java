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
import com.equiowork.backend.employerlanding.model.JobApplication;
import com.equiowork.backend.employerlanding.model.JobPosting;
import com.equiowork.backend.employerlanding.model.JobStatus;
import com.equiowork.backend.employerlanding.repository.JobApplicationRepository;
import com.equiowork.backend.employerlanding.repository.JobPostingRepository;
import com.equiowork.backend.model.Account;
import com.equiowork.backend.model.Employee;
import com.equiowork.backend.repository.AccountRepository;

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
        if (applicationRepository.existsByJobPosting_IdAndEmployee_Id(jobId, employeeId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied to this job.");
        }

        Account account = accountRepository.findById(employeeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Employee account not found."));
        if (!(account instanceof Employee employee)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only employee accounts can apply to jobs.");
        }

        JobApplication application = new JobApplication();
        application.setJobPosting(job);
        application.setEmployee(employee);
        application.setExperience(request.experience());
        application.setNote(request.note());
        application.setStatus(ApplicationStatus.PENDING);
        application.setAppliedAt(Instant.now());
        JobApplication saved = applicationRepository.save(application);
        int queuePosition = (int) applicationRepository.countByJobPosting_Id(jobId);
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
        JobApplication application = applicationRepository.findByIdAndJobPosting_Id(applicationId, jobId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Applicant not found."));
        if (application.getStatus() == ApplicationStatus.ACCEPTED) {
            List<JobApplication> current = applicationRepository.findByJobPosting_IdOrderByAppliedAtAscIdAsc(jobId);
            int position = current.indexOf(application) + 1;
            return employerJobService.toApplicantResponse(application, position);
        }

        List<JobApplication> queue = applicationRepository.findByJobPosting_IdOrderByAppliedAtAscIdAsc(jobId);
        JobApplication firstPending = queue.stream()
            .filter(item -> item.getStatus() == ApplicationStatus.PENDING)
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "There are no pending applicants."));
        if (!firstPending.getId().equals(applicationId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "FCFS is enabled. Accept the earliest pending applicant first."
            );
        }

        application.setStatus(ApplicationStatus.ACCEPTED);
        application.setAcceptedAt(Instant.now());
        application.setAgreedPayAmount(job.getPayAmount());
        int position = queue.indexOf(application) + 1;
        return employerJobService.toApplicantResponse(application, position);
    }
}
