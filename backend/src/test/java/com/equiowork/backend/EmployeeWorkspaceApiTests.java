package com.equiowork.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.Employer;
import com.equiowork.backend.model.JobApplication;
import com.equiowork.backend.model.JobPosting;
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.JobApplicationRepository;
import com.equiowork.backend.repository.JobPostingRepository;
import com.equiowork.backend.security.JwtUtil;

@SpringBootTest
@AutoConfigureMockMvc
class EmployeeWorkspaceApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private JobPostingRepository jobPostingRepository;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    private Employee employee;
    private String employeeToken;
    private JobPosting job;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        employee.setEmail("employee-" + UUID.randomUUID() + "@equiwork.test");
        employee.setPasswordHash("test-hash");
        employee.setFirstName("Test");
        employee.setLastName("Worker");
        employee = accountRepository.save(employee);
        employeeToken = JwtUtil.generateToken(employee.getId(), employee.getEmail(), employee.getRoleName());

        job = new JobPosting();
        job.setTitle("Garden cleanup");
        job.setDescription("Trim plants and tidy the yard.");
        job.setCategory("Household & Care");
        job.setLocation("Batangas City");
        job.setEmploymentType("Part-time");
        job.setRateAmount(500);
        job.setRateUnit("day");
        job = jobPostingRepository.save(job);
    }

    @Test
    void profileAndSettingsArePersistedForAuthenticatedEmployee() throws Exception {
        mockMvc.perform(get("/api/employee/profile"))
            .andExpect(status().is4xxClientError());

        mockMvc.perform(put("/api/employee/profile")
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "firstName": "Maya",
                      "lastName": "Santos",
                      "mobileNumber": "+63 917 000 0000",
                      "profileLocation": "Lipa City",
                      "expectedSalary": "₱600 / day",
                      "bio": "Experienced gardener",
                      "skills": ["Gardening", "Plant care"],
                      "available": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.firstName").value("Maya"))
            .andExpect(jsonPath("$.name").value("Maya Santos"))
            .andExpect(jsonPath("$.skills[0]").value("Gardening"))
            .andExpect(jsonPath("$.available").value(false))
            .andExpect(jsonPath("$.completedJobsCount").value(0))
            .andExpect(jsonPath("$.reviewSummary.averageRating").value(0.0))
            .andExpect(jsonPath("$.reviewSummary.reviewCount").value(0))
            .andExpect(jsonPath("$.reviewSummary.reviews").isEmpty());

        mockMvc.perform(put("/api/employee/settings")
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "jobAlertsEnabled": false,
                      "autoQueueMatches": true,
                      "searchRadius": "Within 30 km (Provincial)",
                      "payoutMethod": "Maya",
                      "payoutAccount": "09170000000",
                      "hidePhoneUntilMatch": true
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.jobAlertsEnabled").value(false))
            .andExpect(jsonPath("$.searchRadius").value("Within 30 km (Provincial)"))
            .andExpect(jsonPath("$.payoutMethod").value("Maya"));

        mockMvc.perform(get("/api/employee/settings")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.payoutAccount").value("09170000000"));
    }

    @Test
    void employeeProfileIncludesPersistedEmployerReviewsAndAverage() throws Exception {
        Employer employer = new Employer();
        employer.setEmail("reviewing-employer-" + UUID.randomUUID() + "@equiwork.test");
        employer.setPasswordHash("test-hash");
        employer.setFirstName("Taylor");
        employer.setLastName("Employer");
        employer = accountRepository.save(employer);
        job.setEmployer(employer);
        jobPostingRepository.save(job);

        JobApplication firstReview = new JobApplication();
        firstReview.setEmployee(employee);
        firstReview.setJob(job);
        firstReview.setStatus(JobApplication.Status.COMPLETED);
        firstReview.setEmployerReviewRating(4);
        firstReview.setEmployerReviewComment("Reliable work.");
        firstReview.setEmployerReviewedAt(Instant.now().minusSeconds(60));
        jobApplicationRepository.save(firstReview);

        JobPosting secondJob = new JobPosting();
        secondJob.setTitle("Window cleaning");
        secondJob.setDescription("Clean the windows.");
        secondJob.setEmployer(employer);
        secondJob = jobPostingRepository.save(secondJob);
        JobApplication secondReview = new JobApplication();
        secondReview.setEmployee(employee);
        secondReview.setJob(secondJob);
        secondReview.setStatus(JobApplication.Status.COMPLETED);
        secondReview.setEmployerReviewRating(5);
        secondReview.setEmployerReviewComment("Excellent work.");
        secondReview.setEmployerReviewedAt(Instant.now());
        jobApplicationRepository.save(secondReview);

        for (JobApplication.Status status : List.of(
            JobApplication.Status.APPLIED,
            JobApplication.Status.PENDING,
            JobApplication.Status.ACCEPTED,
            JobApplication.Status.IN_PROGRESS,
            JobApplication.Status.NO_SHOW,
            JobApplication.Status.CANCELLED,
            JobApplication.Status.CANCELLED_AFTER_ARRIVAL
        )) {
            JobPosting nonCompletedJob = new JobPosting();
            nonCompletedJob.setTitle("Non-completed " + status);
            nonCompletedJob.setDescription("A job that is not completed.");
            nonCompletedJob.setCategory("Household & Care");
            nonCompletedJob.setLocation("Batangas City");
            nonCompletedJob.setEmploymentType("Part-time");
            nonCompletedJob.setRateAmount(500);
            nonCompletedJob.setRateUnit("day");
            nonCompletedJob.setEmployer(employer);
            nonCompletedJob = jobPostingRepository.save(nonCompletedJob);

            JobApplication nonCompletedApplication = new JobApplication();
            nonCompletedApplication.setEmployee(employee);
            nonCompletedApplication.setJob(nonCompletedJob);
            nonCompletedApplication.setStatus(status);
            jobApplicationRepository.save(nonCompletedApplication);
        }

        mockMvc.perform(get("/api/employee/profile")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.completedJobsCount").value(2))
            .andExpect(jsonPath("$.reviewSummary.averageRating").value(4.5))
            .andExpect(jsonPath("$.reviewSummary.reviewCount").value(2))
            .andExpect(jsonPath("$.reviewSummary.reviews.length()").value(2))
            .andExpect(jsonPath("$.reviewSummary.reviews[0].rating").value(5))
            .andExpect(jsonPath("$.reviewSummary.reviews[0].reviewerName").value("Taylor Employer"))
            .andExpect(jsonPath("$.reviewSummary.reviews[0].jobTitle").value("Window cleaning"))
            .andExpect(jsonPath("$.reviewSummary.reviews[1].comment").value("Reliable work."));
    }

    @Test
    void registrationAndLoginPreserveTheEmployeeName() throws Exception {
        String email = "registered-" + UUID.randomUUID() + "@equiwork.test";
        mockMvc.perform(post("/api/auth/register/employee")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "%s",
                      "password": "secure-password",
                      "termsAccepted": true,
                      "preferredRoles": ["Gardener"],
                      "preferredLocations": ["Batangas City"],
                      "firstName": "Mina",
                      "lastName": "Reyes"
                    }
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("EMPLOYEE"));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","password":"secure-password"}
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.firstName").value("Mina"))
            .andExpect(jsonPath("$.lastName").value("Reyes"))
            .andExpect(jsonPath("$.name").value("Mina Reyes"));
    }

    @Test
    void employeeCanSaveAndApplyToAJobAndCancelOnlyTheirPendingApplication() throws Exception {
        mockMvc.perform(post("/api/employee/saved-jobs/{jobId}", job.getId())
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employee/saved-jobs")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(job.getId()));

        mockMvc.perform(post("/api/employee/applications/{jobId}", job.getId())
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"coverNote\":\"Available this weekend\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("APPLIED"))
            .andExpect(jsonPath("$.coverNote").value("Available this weekend"));

        mockMvc.perform(delete("/api/employee/applications/{jobId}", job.getId())
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employee/applications")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("CANCELLED"))
            .andExpect(jsonPath("$[0].cancelledAt").isNotEmpty());
    }

    @Test
    void employeeApplicationResponseIncludesItsFcfsQueuePosition() throws Exception {
        Employee earlierApplicant = new Employee();
        earlierApplicant.setEmail("earlier-" + UUID.randomUUID() + "@equiwork.test");
        earlierApplicant.setPasswordHash("test-hash");
        earlierApplicant = accountRepository.save(earlierApplicant);

        Employee cancelledApplicant = new Employee();
        cancelledApplicant.setEmail("cancelled-" + UUID.randomUUID() + "@equiwork.test");
        cancelledApplicant.setPasswordHash("test-hash");
        cancelledApplicant = accountRepository.save(cancelledApplicant);

        JobApplication cancelledApplication = new JobApplication();
        cancelledApplication.setEmployee(cancelledApplicant);
        cancelledApplication.setJob(job);
        cancelledApplication.setStatus(JobApplication.Status.CANCELLED);
        cancelledApplication.setAppliedAt(Instant.now().minusSeconds(120));
        jobApplicationRepository.save(cancelledApplication);

        JobApplication earlierApplication = new JobApplication();
        earlierApplication.setEmployee(earlierApplicant);
        earlierApplication.setJob(job);
        earlierApplication.setStatus(JobApplication.Status.PENDING);
        earlierApplication.setAppliedAt(Instant.now().minusSeconds(60));
        jobApplicationRepository.save(earlierApplication);

        mockMvc.perform(post("/api/employee/applications/{jobId}", job.getId())
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"coverNote\":\"Available this weekend\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.queuePosition").value(2))
            .andExpect(jsonPath("$.appliedAt").isNotEmpty());

        mockMvc.perform(get("/api/employee/applications")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].queuePosition").value(2));
    }

    @Test
    void employeeApplicationHistoryIsReturnedEarliestFirst() throws Exception {
        JobPosting earlierJob = new JobPosting();
        earlierJob.setTitle("Earlier job");
        earlierJob.setDescription("Earlier application timestamp");
        earlierJob = jobPostingRepository.save(earlierJob);

        Instant laterTime = Instant.now();
        JobApplication laterApplication = new JobApplication();
        laterApplication.setEmployee(employee);
        laterApplication.setJob(job);
        laterApplication.setAppliedAt(laterTime);
        jobApplicationRepository.save(laterApplication);

        JobApplication earlierApplication = new JobApplication();
        earlierApplication.setEmployee(employee);
        earlierApplication.setJob(earlierJob);
        earlierApplication.setAppliedAt(laterTime.minusSeconds(30));
        jobApplicationRepository.save(earlierApplication);

        mockMvc.perform(get("/api/employee/applications")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].jobId").value(earlierJob.getId()))
            .andExpect(jsonPath("$[1].jobId").value(job.getId()));
    }

    @Test
    void validationAndServiceExceptionsReturnAnHttpStatusAndMessage() throws Exception {
        mockMvc.perform(put("/api/employee/profile")
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"\",\"lastName\":\"\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Validation failed."));

        mockMvc.perform(post("/api/employee/applications/999999")
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Job not found."));
    }
}
