package com.equiowork.backend.employerlanding.service;

import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.equiowork.backend.employerlanding.dto.EmployerProfileRequest;
import com.equiowork.backend.employerlanding.dto.EmployerProfileResponse;
import com.equiowork.backend.dto.ProfileReview;
import com.equiowork.backend.dto.ProfileReviewSummary;
import com.equiowork.backend.model.Account;
import com.equiowork.backend.model.Company;
import com.equiowork.backend.model.Employer;
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.CompanyRepository;
import com.equiowork.backend.repository.JobApplicationRepository;
import com.equiowork.backend.security.JwtUtil;

@Service
public class EmployerProfileService {

    private final AccountRepository accountRepository;
    private final CompanyRepository companyRepository;
    private final JobApplicationRepository applicationRepository;

    public EmployerProfileService(
        AccountRepository accountRepository,
        CompanyRepository companyRepository,
        JobApplicationRepository applicationRepository
    ) {
        this.accountRepository = accountRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
    }

    @Transactional(readOnly = true)
    public EmployerProfileResponse getProfile(Long employerId) {
        Employer employer = findEmployer(employerId);
        Company company = findCompany(employerId);
        return toResponse(employer, company, null);
    }

    @Transactional
    public EmployerProfileResponse updateProfile(Long employerId, EmployerProfileRequest request) {
        Employer employer = findEmployer(employerId);
        Company company = findCompany(employerId);
        String email = request.email().strip();

        accountRepository.findByEmail(email)
            .filter(account -> !account.getId().equals(employerId))
            .ifPresent(account -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "That email address is already registered.");
            });

        employer.setEmail(email);
        employer.setFirstName(request.firstName().strip());
        employer.setLastName(request.lastName().strip());
        employer.setRoleTitle(trimToNull(request.roleTitle()));
        company.setName(request.companyName().strip());
        company.setCountry(trimToNull(request.country()));
        company.setAreaCode(trimToNull(request.areaCode()));
        company.setPhoneNumber(trimToNull(request.phoneNumber()));
        company.setFullPhoneNumber(joinPhone(company.getAreaCode(), company.getPhoneNumber()));
        company.setIndustry(trimToNull(request.industry()));
        company.setLocation(trimToNull(request.companyLocation()));
        company.setTeamSize(trimToNull(request.teamSize()));
        company.setWebsite(trimToNull(request.website()));
        company.setBio(trimToNull(request.bio()));
        company.setTimezone(trimToNull(request.timezone()));
        company.setPublicVisibility(request.publicVisibility());

        accountRepository.save(employer);
        companyRepository.save(company);

        String token = JwtUtil.generateToken(employer.getId(), employer.getEmail(), employer.getRoleName());
        return toResponse(employer, company, token);
    }

    private Employer findEmployer(Long employerId) {
        Account account = accountRepository.findById(employerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Employer account not found."));
        if (!(account instanceof Employer employer)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only employer accounts can access this profile.");
        }
        return employer;
    }

    private Company findCompany(Long employerId) {
        return companyRepository.findByOwner_Id(employerId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Complete company setup before editing the employer profile."
            ));
    }

    private EmployerProfileResponse toResponse(Employer employer, Company company, String token) {
        String name = Stream.of(employer.getFirstName(), employer.getLastName())
            .filter(part -> part != null && !part.isBlank())
            .collect(Collectors.joining(" "));
        return new EmployerProfileResponse(
            employer.getId(),
            company.getId(),
            employer.getEmail(),
            employer.getRoleName(),
            employer.getFirstName(),
            employer.getLastName(),
            name,
            employer.getRoleTitle(),
            company.getName(),
            company.getCountry(),
            company.getAreaCode(),
            company.getPhoneNumber(),
            company.getFullPhoneNumber(),
            company.getIndustry(),
            company.getLocation(),
            company.getTeamSize(),
            company.getWebsite(),
            company.getBio(),
            company.getTimezone(),
            company.isPublicVisibility(),
            reviewSummary(employer),
            token
        );
    }

    private ProfileReviewSummary reviewSummary(Employer employer) {
        java.util.List<ProfileReview> reviews = applicationRepository
            .findEmployeeReviewsForEmployer(employer.getId())
            .stream()
            .map(application -> {
                var job = application.getJob();
                var record = application.getDigitalRecord();
                if (job == null && record == null) {
                    throw new IllegalStateException("Reviewed application is not attached to a job or digital record.");
                }
                return new ProfileReview(
                    application.getId(),
                    job == null ? record.getTitle() : job.getTitle(),
                    reviewerName(
                        application.getEmployee().getFirstName(),
                        application.getEmployee().getLastName(),
                        "Employee"
                    ),
                    application.getEmployeeReviewRating(),
                    application.getEmployeeReviewComment(),
                    application.getEmployeeReviewedAt()
                );
            })
            .toList();
        return ProfileReviewSummary.from(reviews);
    }

    private String reviewerName(String firstName, String lastName, String fallback) {
        String name = Stream.of(firstName, lastName)
            .filter(part -> part != null && !part.isBlank())
            .collect(Collectors.joining(" "));
        return name.isBlank() ? fallback : name;
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private String joinPhone(String areaCode, String phoneNumber) {
        return Stream.of(areaCode, phoneNumber)
            .filter(part -> part != null && !part.isBlank())
            .collect(Collectors.joining(" "));
    }
}
