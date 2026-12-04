package com.equiowork.backend.employerlanding.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.equiowork.backend.employerlanding.dto.ApplicantResponse;
import com.equiowork.backend.employerlanding.dto.ApplicantStatusRequest;
import com.equiowork.backend.employerlanding.dto.ApplicantSubmitRequest;
import com.equiowork.backend.employerlanding.dto.ReviewRequest;
import com.equiowork.backend.employerlanding.model.ApplicationStatus;
import com.equiowork.backend.employerlanding.model.JobStatus;
import com.equiowork.backend.model.Account;
import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.Employer;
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
            .filter(item -> !isCancelled(item))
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
                .filter(item -> !isCancelled(item))
                .toList();
            int position = current.indexOf(application) + 1;
            return employerJobService.toApplicantResponse(application, position);
        }

        List<JobApplication> queue = applicationRepository.findByJob_IdOrderByAppliedAtAscIdAsc(jobId).stream()
            .filter(item -> !isCancelled(item))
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
        application.setAgreedPayAmount(job.getPayAmount() == null
            ? BigDecimal.valueOf(job.getRateAmount())
            : job.getPayAmount());
        int position = queue.indexOf(application) + 1;
        return employerJobService.toApplicantResponse(application, position);
    }

    @Transactional
    public ApplicantResponse confirmArrival(Long employerId, Long jobId, Long applicationId) {
        JobApplication application = findEmployerApplication(employerId, jobId, applicationId);
        requireStatus(application, JobApplication.Status.ACCEPTED, "Only accepted applicants can be marked as arrived.");
        application.setArrivedAt(Instant.now());
        application.setStatus(JobApplication.Status.IN_PROGRESS);
        return toResponse(application);
    }

    @Transactional
    public ApplicantResponse cancelAfterArrival(Long employerId, Long jobId, Long applicationId) {
        JobApplication application = findEmployerApplication(employerId, jobId, applicationId);
        requireStatus(
            application,
            JobApplication.Status.IN_PROGRESS,
            "Only an accepted applicant with confirmed arrival can be cancelled after arrival."
        );
        if (application.getArrivedAt() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Arrival must be confirmed before cancellation.");
        }
        BigDecimal agreedPay = application.getAgreedPayAmount();
        if (agreedPay == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Agreed pay is not recorded for this application.");
        }
        Instant cancelledAt = Instant.now();
        application.setCancellationCompensationAmount(
            agreedPay.multiply(new BigDecimal("0.30")).setScale(2, RoundingMode.HALF_UP)
        );
        application.setCancelledAt(cancelledAt);
        application.setCancelledAfterArrivalAt(cancelledAt);
        application.setStatus(JobApplication.Status.CANCELLED_AFTER_ARRIVAL);
        return toResponse(application);
    }

    @Transactional
    public ApplicantResponse markNoShow(Long employerId, Long jobId, Long applicationId) {
        JobApplication application = findEmployerApplication(employerId, jobId, applicationId);
        requireStatus(application, JobApplication.Status.ACCEPTED, "Only accepted applicants can be marked as a no-show.");
        application.setNoShowAt(Instant.now());
        application.setStatus(JobApplication.Status.NO_SHOW);
        return toResponse(application);
    }

    @Transactional
    public ApplicantResponse markCompleted(Long employerId, Long jobId, Long applicationId) {
        JobApplication application = findEmployerApplication(employerId, jobId, applicationId);
        requireStatus(
            application,
            JobApplication.Status.IN_PROGRESS,
            "Only an applicant with confirmed arrival can be marked as completed."
        );
        application.setCompletedAt(Instant.now());
        application.setStatus(JobApplication.Status.COMPLETED);
        return toResponse(application);
    }

    @Transactional
    public ApplicantResponse reviewEmployer(Long employeeId, Long applicationId, ReviewRequest request) {
        Account account = accountRepository.findById(employeeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Employee account not found."));
        if (!(account instanceof Employee)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employee account required.");
        }
        JobApplication application = applicationRepository.findForUpdateById(applicationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
        if (!application.getEmployee().getId().equals(employeeId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the applicant can review this employer.");
        }
        if (application.getStatus() != JobApplication.Status.CANCELLED_AFTER_ARRIVAL
            && application.getStatus() != JobApplication.Status.COMPLETED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "You can review the employer only after a cancellation after arrival or completion."
            );
        }
        if (application.getEmployeeReviewedAt() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reviewed this employer.");
        }
        application.setEmployeeReviewRating(request.rating());
        application.setEmployeeReviewComment(cleanComment(request.comment()));
        application.setEmployeeReviewedAt(Instant.now());
        return toResponse(application);
    }

    @Transactional
    public ApplicantResponse reviewEmployee(Long employerId, Long applicationId, ReviewRequest request) {
        Account account = accountRepository.findById(employerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Employer account not found."));
        if (!(account instanceof Employer)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employer account required.");
        }
        JobApplication application = applicationRepository.findForUpdateById(applicationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
        Employer jobEmployer = application.getJob() != null
            ? application.getJob().getEmployer()
            : application.getDigitalRecord() == null ? null : application.getDigitalRecord().getEmployer();
        if (jobEmployer == null || !jobEmployer.getId().equals(employerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the job employer can review this applicant.");
        }
        if (application.getStatus() != JobApplication.Status.NO_SHOW
            && application.getStatus() != JobApplication.Status.COMPLETED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "You can review the employee only after a no-show or completion."
            );
        }
        if (application.getEmployerReviewedAt() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reviewed this employee.");
        }
        application.setEmployerReviewRating(request.rating());
        application.setEmployerReviewComment(cleanComment(request.comment()));
        application.setEmployerReviewedAt(Instant.now());
        return toResponse(application);
    }

    private JobApplication findEmployerApplication(Long employerId, Long jobId, Long applicationId) {
        jobRepository.findForUpdateByIdAndEmployerId(jobId, employerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job posting not found."));
        return applicationRepository.findForUpdateByIdAndJobId(applicationId, jobId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Applicant not found."));
    }

    private ApplicantResponse toResponse(JobApplication application) {
        List<JobApplication> queue;
        if (application.getJob() != null) {
            queue = applicationRepository.findByJob_IdOrderByAppliedAtAscIdAsc(
                application.getJob().getId()
            );
        } else if (application.getDigitalRecord() != null) {
            queue = applicationRepository.findByDigitalRecord_IdOrderByAppliedAtAscIdAsc(
                application.getDigitalRecord().getId()
            );
        } else {
            throw new IllegalStateException("Application is not attached to a job or digital record.");
        }
        queue = queue.stream().filter(item -> !isCancelled(item)).toList();
        int position = queue.indexOf(application) + 1;
        return employerJobService.toApplicantResponse(application, Math.max(position, 0));
    }

    private void requireStatus(
        JobApplication application,
        JobApplication.Status expected,
        String message
    ) {
        if (application.getStatus() != expected) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
    }

    private boolean isCancelled(JobApplication application) {
        return application.getStatus() == JobApplication.Status.CANCELLED
            || application.getStatus() == JobApplication.Status.CANCELLED_AFTER_ARRIVAL;
    }

    private String cleanComment(String comment) {
        return comment == null || comment.isBlank() ? null : comment.strip();
    }
}
