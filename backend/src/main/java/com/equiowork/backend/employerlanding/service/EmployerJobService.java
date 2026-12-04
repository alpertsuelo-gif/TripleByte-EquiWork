package com.equiowork.backend.employerlanding.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.equiowork.backend.employerlanding.dto.ApplicantResponse;
import com.equiowork.backend.employerlanding.dto.JobApplicantsResponse;
import com.equiowork.backend.employerlanding.dto.JobPageResponse;
import com.equiowork.backend.employerlanding.dto.JobRequest;
import com.equiowork.backend.employerlanding.dto.JobResponse;
import com.equiowork.backend.employerlanding.dto.WageCheckRequest;
import com.equiowork.backend.employerlanding.dto.WageCheckResponse;
import com.equiowork.backend.employerlanding.model.ApplicationStatus;
import com.equiowork.backend.employerlanding.model.JobStatus;
import com.equiowork.backend.employerlanding.model.PayPeriod;
import com.equiowork.backend.model.Employer;
import com.equiowork.backend.model.JobApplication;
import com.equiowork.backend.model.JobPosting;
import com.equiowork.backend.model.Company;
import com.equiowork.backend.model.DigitalRecordSnapshot;
import com.equiowork.backend.repository.CompanyRepository;
import com.equiowork.backend.repository.DigitalRecordSnapshotRepository;
import com.equiowork.backend.repository.JobApplicationRepository;
import com.equiowork.backend.repository.JobPostingRepository;
import com.equiowork.backend.repository.SavedJobRepository;

@Service
public class EmployerJobService {

    private final JobPostingRepository jobRepository;
    private final JobApplicationRepository applicationRepository;
    private final CompanyRepository companyRepository;
    private final SavedJobRepository savedJobRepository;
    private final DigitalRecordSnapshotRepository digitalRecordRepository;
    private final WageGuidelineService wageGuidelineService;

    public EmployerJobService(
        JobPostingRepository jobRepository,
        JobApplicationRepository applicationRepository,
        CompanyRepository companyRepository,
        SavedJobRepository savedJobRepository,
        DigitalRecordSnapshotRepository digitalRecordRepository,
        WageGuidelineService wageGuidelineService
    ) {
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.companyRepository = companyRepository;
        this.savedJobRepository = savedJobRepository;
        this.digitalRecordRepository = digitalRecordRepository;
        this.wageGuidelineService = wageGuidelineService;
    }

    public JobPageResponse listJobs(
        Long employerId,
        JobStatus status,
        String query,
        String location,
        String workType,
        String classification,
        int requestedPage,
        int requestedSize
    ) {
        List<JobPosting> filtered = jobRepository.findAllByEmployer_IdOrderByPostedAtDesc(employerId).stream()
            .filter(job -> status == null || job.getStatus() == status)
            .filter(job -> contains(job.getTitle(), query) || contains(job.getDescription(), query))
            .filter(job -> contains(job.getLocation(), location))
            .filter(job -> matches(
                job.getWorkType() == null ? job.getEmploymentType() : job.getWorkType(),
                workType
            ))
            .filter(job -> matches(
                job.getClassification() == null ? job.getCategory() : job.getClassification(),
                classification
            ))
            .toList();

        int page = Math.max(0, requestedPage);
        int size = Math.max(1, Math.min(requestedSize, 100));
        int start = (int) Math.min((long) page * size, filtered.size());
        int end = Math.min(start + size, filtered.size());
        List<JobResponse> content = filtered.subList(start, end).stream()
            .map(this::toJobResponse)
            .toList();
        int totalPages = (int) Math.ceil((double) filtered.size() / size);

        return new JobPageResponse(content, page, size, filtered.size(), totalPages);
    }

    @Transactional
    public JobResponse publish(Long employerId, JobRequest request) {
        WageCheckResponse validation = checkWage(new WageCheckRequest(
            request.location(),
            request.classification(),
            request.payAmount(),
            request.currency(),
            request.payPeriod()
        ));
        if (!validation.eligible()) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                validation.message() + " " + validation.disclaimer()
            );
        }

        Company company = companyRepository.findByOwner_Id(employerId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Complete company setup before publishing a job."
            ));
        Employer employer = company.getOwner();

        JobPosting job = new JobPosting();
        job.setEmployer(employer);
        job.setCompany(company);
        job.setTitle(request.title().strip());
        job.setLocation(request.location().strip());
        job.setCategory(request.classification().strip());
        job.setEmploymentType(request.workType().strip());
        job.setRateAmount(request.payAmount().doubleValue());
        job.setRateUnit(request.payPeriod().name().toLowerCase(Locale.ROOT));
        job.setPayAmount(request.payAmount());
        job.setCurrency(request.currency().strip().toUpperCase(Locale.ROOT));
        job.setPayPeriod(request.payPeriod());
        job.setWorkType(request.workType().strip());
        job.setClassification(request.classification().strip());
        job.setDescription(request.description().strip());
        job.setStatus(JobStatus.ACTIVE);
        Instant postedAt = Instant.now();
        job.setPostedAt(postedAt);
        job.setCreatedAt(postedAt);
        job.setWageGuidelineVersion(validation.guidelineVersion());
        job.setGuidelineMinimum(validation.minimumAmount());
        job.setSourceLabel(validation.sourceLabel());
        job.setValidationStatus("MEETS_GUIDELINE");
        return toJobResponse(jobRepository.save(job));
    }

    public WageCheckResponse checkWage(WageCheckRequest request) {
        return wageGuidelineService.check(
            request.classification(),
            request.payAmount(),
            request.currency(),
            request.payPeriod()
        );
    }

    @Transactional
    public JobResponse updateStatus(Long employerId, Long jobId, JobStatus status) {
        JobPosting job = getOwnedJob(employerId, jobId);
        job.setStatus(status);
        job.setArchivedAt(status == JobStatus.ARCHIVED ? Instant.now() : null);
        return toJobResponse(job);
    }

    @Transactional
    public void deleteArchivedJob(Long employerId, Long jobId) {
        JobPosting job = getOwnedJob(employerId, jobId);
        if (job.getStatus() != JobStatus.ARCHIVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only archived postings can be permanently deleted.");
        }
        List<JobApplication> applications = applicationRepository.findByJob_IdOrderByAppliedAtAscIdAsc(jobId);
        if (applications.stream().anyMatch(application -> !isFinalStatus(application.getStatus()))) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "An archived posting cannot be deleted while it has applications that are still in progress."
            );
        }
        if (!applications.isEmpty()) {
            DigitalRecordSnapshot snapshot = digitalRecordRepository.save(
                new DigitalRecordSnapshot(job, Instant.now())
            );
            applications.forEach(application -> {
                application.setDigitalRecord(snapshot);
                application.setJob(null);
            });
            applicationRepository.saveAllAndFlush(applications);
        }
        savedJobRepository.deleteByJob_Id(jobId);
        jobRepository.delete(job);
    }

    @Transactional(readOnly = true)
    public List<JobApplicantsResponse> listAllApplicants(Long employerId) {
        List<JobPosting> jobs = jobRepository.findAllByEmployer_IdOrderByPostedAtDesc(employerId);
        List<JobApplication> applications =
            applicationRepository.findByJob_Employer_IdOrderByAppliedAtAscIdAsc(employerId);
        Map<Long, List<JobApplication>> applicationsByJob = applications.stream()
            .collect(Collectors.groupingBy(
                application -> application.getJob().getId(),
                LinkedHashMap::new,
                Collectors.toList()
            ));

        List<JobApplicantsResponse> result = new ArrayList<>();
        for (JobPosting job : jobs) {
            List<JobApplication> jobApplications = applicationsByJob.get(job.getId());
            if (jobApplications != null && !jobApplications.isEmpty()) {
                result.add(toJobApplicantsResponse(job, jobApplications));
            }
        }
        for (DigitalRecordSnapshot snapshot : digitalRecordRepository
            .findByEmployer_IdOrderByPostedAtDescIdDesc(employerId)) {
            List<JobApplication> recordApplications =
                applicationRepository.findByDigitalRecord_IdOrderByAppliedAtAscIdAsc(snapshot.getId());
            if (!recordApplications.isEmpty()) {
                result.add(toJobApplicantsResponse(snapshot, recordApplications));
            }
        }
        result.sort(Comparator.comparing(
            JobApplicantsResponse::postedAt,
            Comparator.nullsLast(Comparator.reverseOrder())
        ));
        return result;
    }

    @Transactional(readOnly = true)
    public JobApplicantsResponse listApplicants(Long employerId, Long jobId) {
        JobPosting job = getOwnedJob(employerId, jobId);
        List<JobApplication> applications = applicationRepository.findByJob_IdOrderByAppliedAtAscIdAsc(jobId);
        return new JobApplicantsResponse(
            job.getId(),
            job.getTitle(),
            job.getLocation(),
            toApplicantResponses(applications),
            job.getGuidelineMinimum(),
            job.getWageGuidelineVersion(),
            job.getSourceLabel(),
            validationStatus(job),
            WageGuidelineService.DISCLAIMER,
            job.getDescription(),
            job.getPayAmount() == null ? java.math.BigDecimal.valueOf(job.getRateAmount()) : job.getPayAmount(),
            job.getCurrency(),
            payPeriod(job),
            job.getWorkType() == null ? job.getEmploymentType() : job.getWorkType(),
            job.getClassification() == null ? job.getCategory() : job.getClassification(),
            job.getPostedAt() == null ? job.getCreatedAt() : job.getPostedAt(),
            job.getArchivedAt(),
            false
        );
    }

    private JobApplicantsResponse toJobApplicantsResponse(
        JobPosting job,
        List<JobApplication> applications
    ) {
        return new JobApplicantsResponse(
            job.getId(),
            job.getTitle(),
            job.getLocation(),
            toApplicantResponses(applications),
            job.getGuidelineMinimum(),
            job.getWageGuidelineVersion(),
            job.getSourceLabel(),
            validationStatus(job),
            WageGuidelineService.DISCLAIMER,
            job.getDescription(),
            job.getPayAmount() == null ? java.math.BigDecimal.valueOf(job.getRateAmount()) : job.getPayAmount(),
            job.getCurrency(),
            payPeriod(job),
            job.getWorkType() == null ? job.getEmploymentType() : job.getWorkType(),
            job.getClassification() == null ? job.getCategory() : job.getClassification(),
            job.getPostedAt() == null ? job.getCreatedAt() : job.getPostedAt(),
            job.getArchivedAt(),
            false
        );
    }

    private JobApplicantsResponse toJobApplicantsResponse(
        DigitalRecordSnapshot snapshot,
        List<JobApplication> applications
    ) {
        return new JobApplicantsResponse(
            snapshot.getSourceJobId(),
            snapshot.getTitle(),
            snapshot.getLocation(),
            toApplicantResponses(applications),
            snapshot.getGuidelineMinimum(),
            snapshot.getWageGuidelineVersion(),
            snapshot.getSourceLabel(),
            snapshot.getValidationStatus() == null ? "NOT_CHECKED" : snapshot.getValidationStatus(),
            WageGuidelineService.DISCLAIMER,
            snapshot.getDescription(),
            snapshot.getPayAmount() == null
                ? java.math.BigDecimal.valueOf(snapshot.getRateAmount())
                : snapshot.getPayAmount(),
            snapshot.getCurrency(),
            snapshot.getPayPeriod(),
            snapshot.getWorkType() == null ? snapshot.getEmploymentType() : snapshot.getWorkType(),
            snapshot.getClassification() == null ? snapshot.getCategory() : snapshot.getClassification(),
            snapshot.getPostedAt(),
            snapshot.getArchivedAt(),
            true
        );
    }

    private List<ApplicantResponse> toApplicantResponses(List<JobApplication> applications) {
        List<ApplicantResponse> response = new ArrayList<>();
        int queuePosition = 0;
        for (JobApplication application : applications) {
            if (!isCancelled(application)) {
                queuePosition++;
            }
            response.add(toApplicantResponse(application, isCancelled(application) ? 0 : queuePosition));
        }
        return response;
    }

    ApplicantResponse toApplicantResponse(JobApplication application, int queuePosition) {
        var employee = application.getEmployee();
        JobPosting job = application.getJob();
        DigitalRecordSnapshot snapshot = application.getDigitalRecord();
        if (job == null && snapshot == null) {
            throw new IllegalStateException("Application is not attached to a job or digital record.");
        }
        Long jobId = job == null ? snapshot.getSourceJobId() : job.getId();
        java.math.BigDecimal guidelineMinimum = job == null
            ? snapshot.getGuidelineMinimum()
            : job.getGuidelineMinimum();
        int guidelineVersion = job == null
            ? snapshot.getWageGuidelineVersion()
            : job.getWageGuidelineVersion();
        String sourceLabel = job == null ? snapshot.getSourceLabel() : job.getSourceLabel();
        String validationStatus = job == null
            ? snapshot.getValidationStatus() == null ? "NOT_CHECKED" : snapshot.getValidationStatus()
            : validationStatus(job);
        String name = ((employee.getFirstName() == null ? "" : employee.getFirstName()) + " "
            + (employee.getLastName() == null ? "" : employee.getLastName())).strip();
        return new ApplicantResponse(
            application.getId(),
            jobId,
            employee.getId(),
            name.isEmpty() ? employee.getEmail() : name,
            employee.getProfileLocation(),
            application.getExperience(),
            application.getNote(),
            toApplicationStatus(application.getStatus()),
            application.getAppliedAt(),
            application.getAcceptedAt(),
            queuePosition,
            application.getAgreedPayAmount(),
            guidelineMinimum,
            guidelineVersion,
            sourceLabel,
            validationStatus,
            WageGuidelineService.DISCLAIMER,
            application.getArrivedAt(),
            application.getNoShowAt(),
            application.getCancelledAfterArrivalAt(),
            application.getCancellationCompensationAmount(),
            application.getEmployeeReviewRating(),
            application.getEmployeeReviewComment(),
            application.getEmployeeReviewedAt(),
            application.getEmployerReviewRating(),
            application.getEmployerReviewComment(),
            application.getEmployerReviewedAt(),
            application.getCancelledAt(),
            application.getCompletedAt()
        );
    }

    JobResponse toJobResponse(JobPosting job) {
        return new JobResponse(
            job.getId(),
            job.getTitle(),
            job.getLocation(),
            job.getPayAmount() == null ? java.math.BigDecimal.valueOf(job.getRateAmount()) : job.getPayAmount(),
            job.getCurrency() == null ? "PHP" : job.getCurrency(),
            payPeriod(job),
            job.getWorkType() == null ? job.getEmploymentType() : job.getWorkType(),
            job.getClassification() == null ? job.getCategory() : job.getClassification(),
            job.getDescription(),
            job.getStatus(),
            job.getPostedAt() == null ? job.getCreatedAt() : job.getPostedAt(),
            job.getArchivedAt(),
            applicationRepository.countByJob_IdAndStatusNotIn(
                job.getId(),
                List.of(JobApplication.Status.CANCELLED, JobApplication.Status.CANCELLED_AFTER_ARRIVAL)
            ),
            job.getWageGuidelineVersion(),
            job.getGuidelineMinimum(),
            job.getSourceLabel(),
            validationStatus(job),
            WageGuidelineService.DISCLAIMER
        );
    }

    private PayPeriod payPeriod(JobPosting job) {
        if (job.getPayPeriod() != null) return job.getPayPeriod();
        if (job.getRateUnit() == null) return null;
        return switch (job.getRateUnit().strip().toLowerCase(Locale.ROOT)) {
            case "hour", "hourly", "per hour" -> PayPeriod.HOURLY;
            case "day", "daily", "per day" -> PayPeriod.DAILY;
            case "job", "per job" -> PayPeriod.PER_JOB;
            default -> null;
        };
    }

    private String validationStatus(JobPosting job) {
        return job.getValidationStatus() == null ? "NOT_CHECKED" : job.getValidationStatus();
    }

    private ApplicationStatus toApplicationStatus(JobApplication.Status status) {
        if (status == JobApplication.Status.APPLIED || status == JobApplication.Status.PENDING) {
            return ApplicationStatus.PENDING;
        }
        return ApplicationStatus.valueOf(status.name());
    }

    private boolean isCancelled(JobApplication application) {
        return application.getStatus() == JobApplication.Status.CANCELLED
            || application.getStatus() == JobApplication.Status.CANCELLED_AFTER_ARRIVAL;
    }

    private boolean isFinalStatus(JobApplication.Status status) {
        return status == JobApplication.Status.COMPLETED
            || status == JobApplication.Status.NO_SHOW
            || status == JobApplication.Status.CANCELLED
            || status == JobApplication.Status.CANCELLED_AFTER_ARRIVAL;
    }

    JobPosting getOwnedJob(Long employerId, Long jobId) {
        return jobRepository.findByIdAndEmployer_Id(jobId, employerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job posting not found."));
    }

    private boolean contains(String value, String filter) {
        return filter == null || filter.isBlank()
            || value != null && value.toLowerCase(Locale.ROOT).contains(filter.strip().toLowerCase(Locale.ROOT));
    }

    private boolean matches(String value, String filter) {
        return filter == null || filter.isBlank() || value != null && value.equalsIgnoreCase(filter.strip());
    }
}
