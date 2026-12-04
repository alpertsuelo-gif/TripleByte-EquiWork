package com.equiowork.backend.employerlanding;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.equiowork.backend.model.Company;
import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.Employer;
import com.equiowork.backend.model.JobApplication;
import com.equiowork.backend.model.JobPosting;
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.CompanyRepository;
import com.equiowork.backend.repository.JobApplicationRepository;
import com.equiowork.backend.repository.JobPostingRepository;
import com.equiowork.backend.security.JwtUtil;

@SpringBootTest
@AutoConfigureMockMvc
class EmployerProfileSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JobPostingRepository jobPostingRepository;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    private Employer employer;
    private String employerToken;
    private String employeeToken;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        employer = new Employer();
        employer.setEmail("employer-" + suffix + "@equiwork.test");
        employer.setPasswordHash("test-hash");
        employer = accountRepository.save(employer);
        employerToken = JwtUtil.generateToken(employer.getId(), employer.getEmail(), employer.getRoleName());

        Company company = new Company();
        company.setName("Test Company");
        company.setOwner(employer);
        companyRepository.save(company);

        Employee employee = new Employee();
        employee.setEmail("employee-" + suffix + "@equiwork.test");
        employee.setPasswordHash("test-hash");
        employee = accountRepository.save(employee);
        employeeToken = JwtUtil.generateToken(employee.getId(), employee.getEmail(), employee.getRoleName());
    }

    @Test
    void profileUsesTheSharedBearerAuthenticationAndEmployerRole() throws Exception {
        mockMvc.perform(get("/api/employer/profile"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/employer/profile")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/employer/profile")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reviewSummary.averageRating").value(0.0))
            .andExpect(jsonPath("$.reviewSummary.reviewCount").value(0));

        mockMvc.perform(put("/api/employer/profile")
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "updated-employer@equiwork.test",
                      "firstName": "Taylor",
                      "lastName": "Employer",
                      "companyName": "Updated Company",
                      "publicVisibility": true
                    }
                    """))
            .andExpect(status().isOk());
    }

    @Test
    void employerProfileIncludesPersistedEmployeeReviewsAndAverage() throws Exception {
        Employee employee = new Employee();
        employee.setEmail("reviewing-employee-" + UUID.randomUUID() + "@equiwork.test");
        employee.setPasswordHash("test-hash");
        employee.setFirstName("Casey");
        employee.setLastName("Worker");
        employee = accountRepository.save(employee);

        JobPosting job = new JobPosting();
        job.setTitle("Warehouse packing");
        job.setDescription("Pack orders.");
        job.setEmployer(employer);
        job = jobPostingRepository.save(job);

        JobApplication application = new JobApplication();
        application.setEmployee(employee);
        application.setJob(job);
        application.setStatus(JobApplication.Status.COMPLETED);
        application.setEmployeeReviewRating(5);
        application.setEmployeeReviewComment("Clear instructions and fair treatment.");
        application.setEmployeeReviewedAt(Instant.now());
        jobApplicationRepository.save(application);

        mockMvc.perform(get("/api/employer/profile")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reviewSummary.averageRating").value(5.0))
            .andExpect(jsonPath("$.reviewSummary.reviewCount").value(1))
            .andExpect(jsonPath("$.reviewSummary.reviews[0].reviewerName").value("Casey Worker"))
            .andExpect(jsonPath("$.reviewSummary.reviews[0].jobTitle").value("Warehouse packing"))
            .andExpect(jsonPath("$.reviewSummary.reviews[0].rating").value(5));
    }

    @Test
    void employerPatchPreflightAllowsTheSharedCorsConfiguration() throws Exception {
        mockMvc.perform(options("/api/employer/jobs/1")
                .header("Origin", "http://localhost:5500")
                .header("Access-Control-Request-Method", "PATCH")
                .header("Access-Control-Request-Headers", "authorization,content-type"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Methods", org.hamcrest.Matchers.containsString("PATCH")));
    }
}
