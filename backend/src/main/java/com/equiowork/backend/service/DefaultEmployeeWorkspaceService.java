package com.equiowork.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.equiowork.backend.dto.EmployeeProfileRequest;
import com.equiowork.backend.dto.EmployeeProfileResponse;
import com.equiowork.backend.dto.EmployeeSettingsRequest;
import com.equiowork.backend.dto.EmployeeSettingsResponse;
import com.equiowork.backend.dto.ProfileReview;
import com.equiowork.backend.dto.ProfileReviewSummary;
import com.equiowork.backend.model.Account;
import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.EmployeeSettings;
import com.equiowork.backend.model.JobApplication;
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.EmployeeSettingsRepository;
import com.equiowork.backend.repository.JobApplicationRepository;

@Service
public class DefaultEmployeeWorkspaceService implements EmployeeWorkspaceService {

    private final AccountRepository accountRepository;
    private final EmployeeSettingsRepository settingsRepository;
    private final JobApplicationRepository applicationRepository;

    public DefaultEmployeeWorkspaceService(
        AccountRepository accountRepository,
        EmployeeSettingsRepository settingsRepository,
        JobApplicationRepository applicationRepository
    ) {
        this.accountRepository = accountRepository;
        this.settingsRepository = settingsRepository;
        this.applicationRepository = applicationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeProfileResponse getProfile(String email) {
        Employee employee = findEmployee(email);
        return employeeProfileResponse(employee);
    }

    @Override
    @Transactional
    public EmployeeProfileResponse updateProfile(String email, EmployeeProfileRequest request) {
        Employee employee = findEmployee(email);
        employee.setFirstName(request.getFirstName().trim());
        employee.setLastName(request.getLastName().trim());
        employee.setMobileNumber(clean(request.getMobileNumber()));
        employee.setProfileLocation(clean(request.getProfileLocation()));
        employee.setExpectedSalary(clean(request.getExpectedSalary()));
        employee.setBio(clean(request.getBio()));
        employee.setSkills(request.getSkills() == null
            ? new ArrayList<>()
            : new ArrayList<>(request.getSkills().stream()
                .map(String::trim).filter(value -> !value.isEmpty()).distinct().toList()));
        employee.setAvailable(request.isAvailable());
        Employee savedEmployee = accountRepository.save(employee);
        return employeeProfileResponse(savedEmployee);
    }

    @Override
    @Transactional
    public EmployeeSettingsResponse getSettings(String email) {
        Employee employee = findEmployee(email);
        return new EmployeeSettingsResponse(settingsRepository.findByEmployee(employee)
            .orElseGet(() -> createDefaultSettings(employee)));
    }

    @Override
    @Transactional
    public EmployeeSettingsResponse updateSettings(String email, EmployeeSettingsRequest request) {
        Employee employee = findEmployee(email);
        EmployeeSettings settings = settingsRepository.findByEmployee(employee)
            .orElseGet(() -> createDefaultSettings(employee));
        settings.setJobAlertsEnabled(request.isJobAlertsEnabled());
        settings.setAutoQueueMatches(request.isAutoQueueMatches());
        settings.setSearchRadius(clean(request.getSearchRadius()));
        settings.setPayoutMethod(clean(request.getPayoutMethod()));
        settings.setPayoutAccount(clean(request.getPayoutAccount()));
        settings.setHidePhoneUntilMatch(request.isHidePhoneUntilMatch());
        return new EmployeeSettingsResponse(settingsRepository.save(settings));
    }

    private EmployeeSettings createDefaultSettings(Employee employee) {
        EmployeeSettings settings = new EmployeeSettings();
        settings.setEmployee(employee);
        return settingsRepository.save(settings);
    }

    private Employee findEmployee(String email) {
        Account account = accountRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists."));
        if (account instanceof Employee employee) {
            return employee;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employee account required.");
    }

    private ProfileReviewSummary reviewSummary(Employee employee) {
        List<ProfileReview> reviews = applicationRepository
            .findByEmployee_IdAndEmployerReviewRatingIsNotNullOrderByEmployerReviewedAtDescIdDesc(employee.getId())
            .stream()
            .map(application -> {
                var job = application.getJob();
                var record = application.getDigitalRecord();
                if (job == null && record == null) {
                    throw new IllegalStateException("Reviewed application is not attached to a job or digital record.");
                }
                var employer = job == null ? record.getEmployer() : job.getEmployer();
                return new ProfileReview(
                    application.getId(),
                    job == null ? record.getTitle() : job.getTitle(),
                    reviewerName(
                        employer == null ? null : employer.getFirstName(),
                        employer == null ? null : employer.getLastName(),
                        "Employer"
                    ),
                    application.getEmployerReviewRating(),
                    application.getEmployerReviewComment(),
                    application.getEmployerReviewedAt()
                );
            })
            .toList();
        return ProfileReviewSummary.from(reviews);
    }

    private EmployeeProfileResponse employeeProfileResponse(Employee employee) {
        long completedJobsCount = applicationRepository.countByEmployee_IdAndStatus(
            employee.getId(),
            JobApplication.Status.COMPLETED
        );
        return new EmployeeProfileResponse(employee, completedJobsCount, reviewSummary(employee));
    }

    private String reviewerName(String firstName, String lastName, String fallback) {
        String name = Stream.of(firstName, lastName)
            .filter(part -> part != null && !part.isBlank())
            .collect(Collectors.joining(" "));
        return name.isBlank() ? fallback : name;
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
