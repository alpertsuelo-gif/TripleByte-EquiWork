package com.equiowork.backend.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.equiowork.backend.dto.ApplyForJobRequest;
import com.equiowork.backend.dto.JobApplicationResponse;
import com.equiowork.backend.dto.JobPostingRequest;
import com.equiowork.backend.dto.JobResponse;
import com.equiowork.backend.model.Account;
import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.Employer;
import com.equiowork.backend.model.JobApplication;
import com.equiowork.backend.model.JobPosting;
import com.equiowork.backend.model.SavedJob;
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.JobApplicationRepository;
import com.equiowork.backend.repository.JobPostingRepository;
import com.equiowork.backend.repository.SavedJobRepository;

@Service
public class DefaultJobService implements JobService {

    private final AccountRepository accountRepository;
    private final JobPostingRepository jobRepository;
    private final JobApplicationRepository applicationRepository;
    private final SavedJobRepository savedJobRepository;

    public DefaultJobService(
        AccountRepository accountRepository,
        JobPostingRepository jobRepository,
        JobApplicationRepository applicationRepository,
        SavedJobRepository savedJobRepository
    ) {
        this.accountRepository = accountRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.savedJobRepository = savedJobRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobResponse> searchJobs(
        String keyword, String location, String category, String employmentType, Double minPay
    ) {
        return jobRepository.findByOpenTrueOrderByCreatedAtDesc().stream()
            .filter(job -> contains(job.getTitle(), keyword)
                || contains(job.getDescription(), keyword)
                || contains(job.getCategory(), keyword)
                || (job.getEmployer() != null
                    && job.getEmployer().getCompany() != null
                    && contains(job.getEmployer().getCompany().getName(), keyword)))
            .filter(job -> isBlank(location) || contains(job.getLocation(), location))
            .filter(job -> isBlank(category) || equalsIgnoreCase(job.getCategory(), category))
            .filter(job -> isBlank(employmentType) || equalsIgnoreCase(job.getEmploymentType(), employmentType))
            .filter(job -> minPay == null || job.getRateAmount() >= minPay)
            .map(JobResponse::new)
            .toList();
    }

    @Override
    @Transactional
    public JobResponse createJob(String email, JobPostingRequest request) {
        Account account = findAccount(email);
        if (!(account instanceof Employer employer)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employer account required.");
        }
        JobPosting job = new JobPosting();
        job.setEmployer(employer);
        job.setTitle(request.getTitle().trim());
        job.setDescription(request.getDescription().trim());
        job.setCategory(request.getCategory().trim());
        job.setLocation(request.getLocation().trim());
        job.setEmploymentType(request.getEmploymentType().trim());
        job.setRateAmount(request.getRateAmount());
        job.setRateUnit(request.getRateUnit().trim());
        job.setStartSchedule(request.getStartSchedule());
        return new JobResponse(jobRepository.save(job));
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobResponse> getSavedJobs(String email) {
        Employee employee = findEmployee(email);
        return savedJobRepository.findByEmployee(employee).stream()
            .map(SavedJob::getJob)
            .filter(JobPosting::isOpen)
            .map(JobResponse::new)
            .toList();
    }

    @Override
    @Transactional
    public void saveJob(String email, Long jobId) {
        Employee employee = findEmployee(email);
        JobPosting job = findOpenJob(jobId);
        if (savedJobRepository.findByEmployeeAndJobId(employee, jobId).isEmpty()) {
            SavedJob savedJob = new SavedJob();
            savedJob.setEmployee(employee);
            savedJob.setJob(job);
            savedJobRepository.save(savedJob);
        }
    }

    @Override
    @Transactional
    public void removeSavedJob(String email, Long jobId) {
        Employee employee = findEmployee(email);
        SavedJob savedJob = savedJobRepository.findByEmployeeAndJobId(employee, jobId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Saved job not found."));
        savedJobRepository.delete(savedJob);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobApplicationResponse> getApplications(String email) {
        List<JobApplication> applications =
            applicationRepository.findByEmployeeOrderByAppliedAtAscIdAsc(findEmployee(email));
        Map<Long, Integer> queuePositions = new HashMap<>();
        Set<Long> processedJobIds = new HashSet<>();
        Set<Long> processedDigitalRecordIds = new HashSet<>();
        for (JobApplication application : applications) {
            if (application.getJob() != null && processedJobIds.add(application.getJob().getId())) {
                assignQueuePositions(
                    applicationRepository.findByJob_IdOrderByAppliedAtAscIdAsc(application.getJob().getId()),
                    queuePositions
                );
            } else if (application.getDigitalRecord() != null
                && processedDigitalRecordIds.add(application.getDigitalRecord().getId())) {
                assignQueuePositions(
                    applicationRepository.findByDigitalRecord_IdOrderByAppliedAtAscIdAsc(
                        application.getDigitalRecord().getId()
                    ),
                    queuePositions
                );
            } else if (application.getJob() == null && application.getDigitalRecord() == null) {
                throw new IllegalStateException("Application is not attached to a job or digital record.");
            }
        }
        return applications.stream()
            .map(application -> new JobApplicationResponse(
                application, queuePositions.getOrDefault(application.getId(), 0)
            ))
            .toList();
    }

    private void assignQueuePositions(
        List<JobApplication> queue,
        Map<Long, Integer> queuePositions
    ) {
        int position = 0;
        for (JobApplication queued : queue) {
            if (!isCancelled(queued)) {
                position++;
                queuePositions.put(queued.getId(), position);
            }
        }
    }

    @Override
    @Transactional
    public JobApplicationResponse apply(String email, Long jobId, ApplyForJobRequest request) {
        Employee employee = findEmployee(email);
        JobPosting job = findOpenJob(jobId);
        if (applicationRepository.findByEmployeeAndJobId(employee, jobId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied for this job.");
        }
        JobApplication application = new JobApplication();
        application.setEmployee(employee);
        application.setJob(job);
        application.setCoverNote(request.getCoverNote() == null ? null : request.getCoverNote().trim());
        JobApplication saved = applicationRepository.save(application);
        List<JobApplication> queue = applicationRepository.findByJob_IdOrderByAppliedAtAscIdAsc(jobId).stream()
            .filter(item -> !isCancelled(item))
            .toList();
        int queuePosition = queue.indexOf(saved) + 1;
        return new JobApplicationResponse(saved, queuePosition);
    }

    @Override
    @Transactional
    public void cancelApplication(String email, Long jobId) {
        Employee employee = findEmployee(email);
        JobApplication application = applicationRepository.findByEmployeeAndJobId(employee, jobId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
        if (application.getStatus() != JobApplication.Status.APPLIED
            && application.getStatus() != JobApplication.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending applications can be cancelled.");
        }
        application.setCancelledAt(Instant.now());
        application.setStatus(JobApplication.Status.CANCELLED);
        applicationRepository.save(application);
    }

    private Employee findEmployee(String email) {
        Account account = findAccount(email);
        if (account instanceof Employee employee) {
            return employee;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employee account required.");
    }

    private Account findAccount(String email) {
        return accountRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists."));
    }

    private JobPosting findOpenJob(Long jobId) {
        JobPosting job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found."));
        if (!job.isOpen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This job is no longer accepting applications.");
        }
        return job;
    }

    private boolean contains(String value, String query) {
        return isBlank(query) || (value != null && value.toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT)));
    }

    private boolean equalsIgnoreCase(String value, String query) {
        return value != null && value.equalsIgnoreCase(query.trim());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean isCancelled(JobApplication application) {
        return application.getStatus() == JobApplication.Status.CANCELLED
            || application.getStatus() == JobApplication.Status.CANCELLED_AFTER_ARRIVAL;
    }
}
