package com.equiowork.backend.employerlanding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.equiowork.backend.employerlanding.model.ApplicationStatus;
import com.equiowork.backend.employerlanding.model.JobStatus;
import com.equiowork.backend.employerlanding.model.PayPeriod;
import com.equiowork.backend.employerlanding.dto.ApplicantStatusRequest;
import com.equiowork.backend.employerlanding.dto.EmployerProfileRequest;
import com.equiowork.backend.employerlanding.service.EmployerJobService;
import com.equiowork.backend.employerlanding.service.EmployerProfileService;
import com.equiowork.backend.employerlanding.service.JobApplicationService;
import com.equiowork.backend.employerlanding.service.WageGuidelineService;
import com.equiowork.backend.model.Company;
import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.Employer;
import com.equiowork.backend.model.JobApplication;
import com.equiowork.backend.model.JobPosting;
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.CompanyRepository;
import com.equiowork.backend.repository.JobApplicationRepository;
import com.equiowork.backend.repository.JobPostingRepository;

@SpringBootTest
@Transactional
class EmployerFeatureIntegrationTest {

    @Autowired
    private WageGuidelineService wageGuidelineService;

    @Autowired
    private JobApplicationService jobApplicationService;

    @Autowired
    private EmployerJobService employerJobService;

    @Autowired
    private EmployerProfileService employerProfileService;

    @Autowired
    private JobPostingRepository jobRepository;

    @Autowired
    private JobApplicationRepository applicationRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void seededWageGuidelinesAllowAtMinimumAndRejectBelowMinimum() {
        var eligible = wageGuidelineService.check(
            "Construction & Trades", new BigDecimal("560.00"), "PHP", PayPeriod.DAILY
        );
        var belowMinimum = wageGuidelineService.check(
            "Construction & Trades", new BigDecimal("559.99"), "PHP", PayPeriod.DAILY
        );

        assertTrue(eligible.eligible());
        assertEquals(1, eligible.guidelineVersion());
        assertFalse(belowMinimum.eligible());
        assertTrue(belowMinimum.message().contains("560.00"));
    }

    @Test
    void employerCannotAcceptALaterPendingApplicantFirst() {
        Fixture fixture = createFixture("fcfs-reject");
        ResponseStatusException outOfOrder = assertThrows(
            ResponseStatusException.class,
            () -> jobApplicationService.updateStatus(
                fixture.employer().getId(),
                fixture.job().getId(),
                fixture.secondApplication().getId(),
                new ApplicantStatusRequest(ApplicationStatus.ACCEPTED)
            )
        );
        assertEquals(HttpStatus.CONFLICT, outOfOrder.getStatusCode());
    }

    @Test
    void employerCanAcceptTheEarliestPendingApplicant() {
        Fixture fixture = createFixture("fcfs-accept");
        var accepted = jobApplicationService.updateStatus(
            fixture.employer().getId(),
            fixture.job().getId(),
            fixture.firstApplication().getId(),
            new ApplicantStatusRequest(ApplicationStatus.ACCEPTED)
        );

        assertEquals(ApplicationStatus.ACCEPTED, accepted.status());
        assertEquals(new BigDecimal("560.00"), accepted.agreedPayAmount());
    }

    @Test
    void employerRecordsIncludeCancelledApplicationsWithoutChangingFcfsPositions() {
        Fixture fixture = createFixture("fcfs-order");
        Employee cancelledEmployee = employee("fcfs-order-cancelled@example.test");
        JobApplication cancelledApplication = application(
            fixture.job(), cancelledEmployee, Instant.now().minusSeconds(300)
        );
        cancelledApplication.setStatus(JobApplication.Status.CANCELLED);
        applicationRepository.save(cancelledApplication);

        Employee arrivedCancelledEmployee = employee("fcfs-order-arrived-cancelled@example.test");
        JobApplication arrivedCancelledApplication = application(
            fixture.job(), arrivedCancelledEmployee, Instant.now().minusSeconds(400)
        );
        arrivedCancelledApplication.setStatus(JobApplication.Status.CANCELLED_AFTER_ARRIVAL);
        arrivedCancelledApplication.setArrivedAt(Instant.now().minusSeconds(200));
        arrivedCancelledApplication.setCancelledAfterArrivalAt(Instant.now().minusSeconds(100));
        arrivedCancelledApplication.setCancellationCompensationAmount(new BigDecimal("168.00"));
        applicationRepository.save(arrivedCancelledApplication);

        var applicants = employerJobService.listApplicants(
            fixture.employer().getId(), fixture.job().getId()
        ).applicants();

        assertEquals(4, applicants.size());
        assertEquals(arrivedCancelledApplication.getId(), applicants.get(0).id());
        assertEquals(ApplicationStatus.CANCELLED_AFTER_ARRIVAL, applicants.get(0).status());
        assertEquals(0, applicants.get(0).queuePosition());
        assertEquals(cancelledApplication.getId(), applicants.get(1).id());
        assertEquals(ApplicationStatus.CANCELLED, applicants.get(1).status());
        assertEquals(0, applicants.get(1).queuePosition());
        assertEquals(fixture.firstApplication().getId(), applicants.get(2).id());
        assertEquals(1, applicants.get(2).queuePosition());
        assertEquals(fixture.secondApplication().getId(), applicants.get(3).id());
        assertEquals(2, applicants.get(3).queuePosition());
    }

    @Test
    void employerProfileCanLoadAndPersistAccountAndCompanyDetails() {
        Employer employer = new Employer();
        employer.setEmail("profile-employer@example.test");
        employer.setPasswordHash("test-password-hash");
        employer.setFirstName("Taylor");
        employer.setLastName("Employer");
        Employer savedEmployer = (Employer) accountRepository.save(employer);

        Company company = new Company();
        company.setName("Original Company");
        company.setOwner(savedEmployer);
        Company savedCompany = companyRepository.save(company);

        var initial = employerProfileService.getProfile(savedEmployer.getId());
        assertEquals(savedEmployer.getEmail(), initial.email());
        assertEquals(savedCompany.getName(), initial.companyName());

        var updated = employerProfileService.updateProfile(
            savedEmployer.getId(),
            new EmployerProfileRequest(
                "taylor.updated@example.test",
                "Taylor",
                "Employer",
                "Hiring Manager",
                "Updated Company",
                "Philippines",
                "+63",
                "9170000000",
                "Construction",
                "Batangas",
                "11–50 employees",
                "https://example.test",
                "A fair hiring team.",
                "Asia/Manila",
                true
            )
        );

        assertEquals("taylor.updated@example.test", updated.email());
        assertEquals("Taylor Employer", updated.name());
        assertEquals("Updated Company", updated.companyName());
        assertEquals("+63 9170000000", updated.fullPhoneNumber());
        assertEquals("Batangas", updated.companyLocation());
        assertTrue(updated.token() != null && !updated.token().isBlank());

        entityManager.flush();
        entityManager.clear();
        var reloaded = employerProfileService.getProfile(savedEmployer.getId());
        assertEquals("taylor.updated@example.test", reloaded.email());
        assertEquals("Taylor Employer", reloaded.name());
        assertEquals("Updated Company", reloaded.companyName());
        assertEquals("+63 9170000000", reloaded.fullPhoneNumber());
    }

    private Fixture createFixture(String prefix) {
        Employer employer = new Employer();
        employer.setEmail(prefix + "-employer@example.test");
        employer.setPasswordHash("test-password-hash");
        Employer savedEmployer = (Employer) accountRepository.save(employer);

        Company company = new Company();
        company.setName(prefix + " test company");
        company.setOwner(savedEmployer);
        Company savedCompany = companyRepository.save(company);

        JobPosting job = new JobPosting();
        job.setEmployer(savedEmployer);
        job.setCompany(savedCompany);
        job.setTitle("Test task");
        job.setLocation("Batangas City");
        job.setCategory("Construction & Trades");
        job.setEmploymentType("Daily");
        job.setRateAmount(560.00);
        job.setRateUnit("day");
        job.setPayAmount(new BigDecimal("560.00"));
        job.setCurrency("PHP");
        job.setPayPeriod(PayPeriod.DAILY);
        job.setWorkType("Daily");
        job.setClassification("Construction & Trades");
        job.setDescription("Integration test task");
        job.setStatus(JobStatus.ACTIVE);
        job.setPostedAt(Instant.now());
        job.setWageGuidelineVersion(1);
        JobPosting savedJob = jobRepository.save(job);

        Employee first = employee(prefix + "-first@example.test");
        Employee second = employee(prefix + "-second@example.test");
        JobApplication firstApplication = application(savedJob, first, Instant.now().minusSeconds(120));
        JobApplication secondApplication = application(savedJob, second, Instant.now().minusSeconds(60));
        JobApplication savedSecondApplication = applicationRepository.save(secondApplication);
        JobApplication savedFirstApplication = applicationRepository.save(firstApplication);
        return new Fixture(savedEmployer, savedJob, savedFirstApplication, savedSecondApplication);
    }

    private Employee employee(String email) {
        Employee employee = new Employee();
        employee.setEmail(email);
        employee.setPasswordHash("test-password-hash");
        employee.setFirstName("Test");
        employee.setLastName("Worker");
        return (Employee) accountRepository.save(employee);
    }

    private JobApplication application(JobPosting job, Employee employee, Instant appliedAt) {
        JobApplication application = new JobApplication();
        application.setJob(job);
        application.setEmployee(employee);
        application.setAppliedAt(appliedAt);
        application.setStatus(JobApplication.Status.PENDING);
        application.setNote("Available for the task");
        return application;
    }

    private record Fixture(
        Employer employer,
        JobPosting job,
        JobApplication firstApplication,
        JobApplication secondApplication
    ) {
    }
}
