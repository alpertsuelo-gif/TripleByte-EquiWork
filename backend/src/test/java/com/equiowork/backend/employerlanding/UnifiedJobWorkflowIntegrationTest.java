package com.equiowork.backend.employerlanding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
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
import com.equiowork.backend.model.SavedJob;
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.CompanyRepository;
import com.equiowork.backend.repository.JobPostingRepository;
import com.equiowork.backend.repository.SavedJobRepository;
import com.equiowork.backend.security.JwtUtil;

@SpringBootTest
@AutoConfigureMockMvc
class UnifiedJobWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JobPostingRepository jobPostingRepository;

    @Autowired
    private SavedJobRepository savedJobRepository;

    private String employerToken;
    private String employeeToken;
    private Employee employee;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        Employer employer = new Employer();
        employer.setEmail("unified-employer-" + suffix + "@equiwork.test");
        employer.setPasswordHash("test-hash");
        employer = accountRepository.save(employer);
        employerToken = JwtUtil.generateToken(employer.getId(), employer.getEmail(), employer.getRoleName());

        Company company = new Company();
        company.setName("Unified Workflow Company");
        company.setOwner(employer);
        companyRepository.save(company);

        employee = new Employee();
        employee.setEmail("unified-employee-" + suffix + "@equiwork.test");
        employee.setPasswordHash("test-hash");
        employee.setFirstName("Alex");
        employee.setLastName("Worker");
        employee = accountRepository.save(employee);
        employeeToken = JwtUtil.generateToken(employee.getId(), employee.getEmail(), employee.getRoleName());
    }

    @Test
    void employerPostingAppearsInEmployeeFeedAndEmployeeApplicationAppearsForEmployer() throws Exception {
        String jobResponse = mockMvc.perform(post("/api/employer/jobs")
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Unified workflow task",
                      "location": "Batangas City",
                      "payAmount": 560,
                      "currency": "PHP",
                      "payPeriod": "DAILY",
                      "workType": "Daily",
                      "classification": "Construction & Trades",
                      "description": "A task shared between both dashboards."
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Unified workflow task"))
            .andExpect(jsonPath("$.guidelineMinimum").value(560.00))
            .andExpect(jsonPath("$.wageGuidelineVersion").value(1))
            .andExpect(jsonPath("$.sourceLabel").value("EquiWork demo guideline"))
            .andExpect(jsonPath("$.validationStatus").value("MEETS_GUIDELINE"))
            .andExpect(jsonPath("$.guidelineDisclaimer").value(containsString("not official wage determinations")))
            .andReturn()
            .getResponse()
            .getContentAsString();
        long jobId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(jobResponse).get("id").asLong();

        mockMvc.perform(get("/api/employer/jobs")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].guidelineMinimum").value(560.00))
            .andExpect(jsonPath("$.content[0].wageGuidelineVersion").value(1))
            .andExpect(jsonPath("$.content[0].sourceLabel").value("EquiWork demo guideline"));

        mockMvc.perform(get("/api/jobs")
                .param("keyword", "Unified workflow task")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(jobId))
            .andExpect(jsonPath("$[0].rateAmount").value(560.0))
            .andExpect(jsonPath("$[0].companyName").value("Unified Workflow Company"))
            .andExpect(jsonPath("$[0].guidelineMinimum").value(560.00))
            .andExpect(jsonPath("$[0].guidelineVersion").value(1))
            .andExpect(jsonPath("$[0].sourceLabel").value("EquiWork demo guideline"))
            .andExpect(jsonPath("$[0].validationStatus").value("MEETS_GUIDELINE"));

        mockMvc.perform(post("/api/employee/applications/{jobId}", jobId)
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"coverNote\":\"Available this week\"}"))
            .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.guidelineMinimum").value(560.00))
                .andExpect(jsonPath("$.guidelineVersion").value(1))
                .andExpect(jsonPath("$.sourceLabel").value("EquiWork demo guideline"))
                .andExpect(jsonPath("$.validationStatus").value("MEETS_GUIDELINE"));

        Employee secondEmployee = new Employee();
        secondEmployee.setEmail("unified-second-" + UUID.randomUUID() + "@equiwork.test");
        secondEmployee.setPasswordHash("test-hash");
        secondEmployee = accountRepository.save(secondEmployee);
        String secondEmployeeToken = JwtUtil.generateToken(
            secondEmployee.getId(), secondEmployee.getEmail(), secondEmployee.getRoleName()
        );
        mockMvc.perform(post("/api/jobs/{jobId}/applications", jobId)
                .header("Authorization", "Bearer " + secondEmployeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"experience\":\"Two years\",\"note\":\"Ready to work\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.queuePosition").value(2))
            .andExpect(jsonPath("$.guidelineMinimum").value(560.00))
            .andExpect(jsonPath("$.sourceLabel").value("EquiWork demo guideline"));

        mockMvc.perform(get("/api/employer/applicants")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].applicants[0].name").value("Alex Worker"));

        String applicantsResponse = mockMvc.perform(get("/api/employer/jobs/{jobId}/applicants", jobId)
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.applicants[0].name").value("Alex Worker"))
            .andExpect(jsonPath("$.applicants[0].status").value("PENDING"))
            .andExpect(jsonPath("$.guidelineMinimum").value(560.00))
            .andExpect(jsonPath("$.sourceLabel").value("EquiWork demo guideline"))
            .andExpect(jsonPath("$.validationStatus").value("MEETS_GUIDELINE"))
            .andReturn()
            .getResponse()
            .getContentAsString();
        long applicationId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(applicantsResponse).get("applicants").get(0).get("id").asLong();

        mockMvc.perform(patch(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}", jobId, applicationId)
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ACCEPTED\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACCEPTED"));

        mockMvc.perform(get("/api/employee/applications")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("ACCEPTED"))
            .andExpect(jsonPath("$[0].guidelineMinimum").value(560.00))
            .andExpect(jsonPath("$[0].sourceLabel").value("EquiWork demo guideline"));
    }

    @Test
    void employerCanDeleteArchivedPostingAndRefreshHistoryWithEmployerSession() throws Exception {
        String jobResponse = mockMvc.perform(post("/api/employer/jobs")
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Archived task to delete",
                      "location": "Batangas City",
                      "payAmount": 560,
                      "currency": "PHP",
                      "payPeriod": "DAILY",
                      "workType": "Daily",
                      "classification": "Construction & Trades",
                      "description": "A job posting used to verify archived deletion."
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        long jobId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(jobResponse).get("id").asLong();

        mockMvc.perform(patch("/api/employer/jobs/{jobId}", jobId)
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ARCHIVED\"}"))
            .andExpect(status().isOk());

        SavedJob savedJob = new SavedJob();
        savedJob.setEmployee(employee);
        savedJob.setJob(jobPostingRepository.findById(jobId).orElseThrow());
        savedJobRepository.save(savedJob);

        mockMvc.perform(delete("/api/employer/jobs/{jobId}", jobId))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/employer/jobs/{jobId}", jobId)
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/employer/jobs/{jobId}", jobId)
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isNoContent());

        assertTrue(savedJobRepository.findByEmployeeAndJobId(employee, jobId).isEmpty());

        mockMvc.perform(get("/api/employer/jobs?page=0&size=1")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(0))
            .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void digitalRecordRetrievalIncludesArchivedPostingLifecycleCompensationAndReviews() throws Exception {
        String jobResponse = mockMvc.perform(post("/api/employer/jobs")
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Historical record task",
                      "location": "Batangas City",
                      "payAmount": 560,
                      "currency": "PHP",
                      "payPeriod": "DAILY",
                      "workType": "Daily",
                      "classification": "Construction & Trades",
                      "description": "A task retained for digital records."
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        long jobId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(jobResponse).get("id").asLong();

        String applicationResponse = mockMvc.perform(post("/api/employee/applications/{jobId}", jobId)
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"coverNote\":\"Available this week\"}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        long applicationId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(applicationResponse).get("id").asLong();

        mockMvc.perform(patch(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}", jobId, applicationId)
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ACCEPTED\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.agreedPayAmount").value(560.00))
            .andExpect(jsonPath("$.acceptedAt").isNotEmpty());

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/arrival", jobId, applicationId)
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.arrivedAt").isNotEmpty());

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/complete", jobId, applicationId)
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.completedAt").isNotEmpty());

        mockMvc.perform(post("/api/employee/applications/{applicationId}/review", applicationId)
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":5,\"comment\":\"Clear instructions.\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employeeReviewedAt").isNotEmpty());

        mockMvc.perform(post("/api/employer/applications/{applicationId}/review", applicationId)
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":4,\"comment\":\"Reliable work.\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employerReviewedAt").isNotEmpty());

        mockMvc.perform(patch("/api/employer/jobs/{jobId}", jobId)
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ARCHIVED\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/employee/applications")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].jobTitle").value("Historical record task"))
            .andExpect(jsonPath("$[0].jobDescription").value("A task retained for digital records."))
            .andExpect(jsonPath("$[0].jobLocation").value("Batangas City"))
            .andExpect(jsonPath("$[0].jobWorkType").value("Daily"))
            .andExpect(jsonPath("$[0].jobClassification").value("Construction & Trades"))
            .andExpect(jsonPath("$[0].jobPayAmount").value(560.00))
            .andExpect(jsonPath("$[0].jobPayUnit").value("day"))
            .andExpect(jsonPath("$[0].jobCurrency").value("PHP"))
            .andExpect(jsonPath("$[0].jobPostingStatus").value("ARCHIVED"))
            .andExpect(jsonPath("$[0].jobPostedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].jobArchivedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].companyName").value("Unified Workflow Company"))
            .andExpect(jsonPath("$[0].agreedPayAmount").value(560.00))
            .andExpect(jsonPath("$[0].acceptedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].arrivedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].completedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].employeeReviewRating").value(5))
            .andExpect(jsonPath("$[0].employerReviewRating").value(4));

        mockMvc.perform(get("/api/employer/applicants")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].jobTitle").value("Historical record task"))
            .andExpect(jsonPath("$[0].applicants[0].status").value("COMPLETED"))
            .andExpect(jsonPath("$[0].applicants[0].agreedPayAmount").value(560.00))
            .andExpect(jsonPath("$[0].applicants[0].completedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].applicants[0].employeeReviewRating").value(5))
            .andExpect(jsonPath("$[0].applicants[0].employerReviewRating").value(4));
    }

    @Test
    void completedArchivedPostingCanBeDeletedWithoutLosingDigitalRecordsOrReviews() throws Exception {
        AcceptedApplication accepted = createAcceptedApplication();

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/arrival",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk());

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/complete",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(post("/api/employee/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":5,\"comment\":\"Clear instructions.\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/employer/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":4,\"comment\":\"Reliable work.\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/employer/jobs/{jobId}", accepted.jobId())
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ARCHIVED\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/employer/jobs/{jobId}", accepted.jobId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employer/jobs")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(0));

        mockMvc.perform(get("/api/employee/applications")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("COMPLETED"))
            .andExpect(jsonPath("$[0].jobTitle").value("Lifecycle workflow task"))
            .andExpect(jsonPath("$[0].jobDescription").value("A task for lifecycle integration testing."))
            .andExpect(jsonPath("$[0].jobLocation").value("Batangas City"))
            .andExpect(jsonPath("$[0].jobPayAmount").value(560.00))
            .andExpect(jsonPath("$[0].companyName").value("Unified Workflow Company"))
            .andExpect(jsonPath("$[0].jobPostingStatus").value("ARCHIVED"))
            .andExpect(jsonPath("$[0].digitalRecord").value(true))
            .andExpect(jsonPath("$[0].acceptedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].arrivedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].completedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].queuePosition").value(1))
            .andExpect(jsonPath("$[0].employeeReviewRating").value(5))
            .andExpect(jsonPath("$[0].employerReviewRating").value(4));

        mockMvc.perform(get("/api/employee/profile")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reviewSummary.reviewCount").value(1))
            .andExpect(jsonPath("$.reviewSummary.averageRating").value(4.0));

        mockMvc.perform(get("/api/employer/applicants")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].digitalRecord").value(true))
            .andExpect(jsonPath("$[0].jobTitle").value("Lifecycle workflow task"))
            .andExpect(jsonPath("$[0].jobDescription").value("A task for lifecycle integration testing."))
            .andExpect(jsonPath("$[0].postedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].applicants[0].queuePosition").value(1))
            .andExpect(jsonPath("$[0].applicants[0].status").value("COMPLETED"))
            .andExpect(jsonPath("$[0].applicants[0].employeeReviewRating").value(5))
            .andExpect(jsonPath("$[0].applicants[0].employerReviewRating").value(4));

        mockMvc.perform(post("/api/employer/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":3,\"comment\":\"Duplicate.\"}"))
            .andExpect(status().isConflict());

        mockMvc.perform(get("/api/employer/profile")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reviewSummary.reviewCount").value(1))
            .andExpect(jsonPath("$.reviewSummary.averageRating").value(5.0));
    }

    @Test
    void archivedPostingWithNonTerminalApplicationsCannotBeDeleted() throws Exception {
        AcceptedApplication accepted = createAcceptedApplication();
        mockMvc.perform(patch("/api/employer/jobs/{jobId}", accepted.jobId())
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ARCHIVED\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/employer/jobs/{jobId}", accepted.jobId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isConflict());

        mockMvc.perform(get("/api/employer/jobs")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].status").value("ARCHIVED"));

        mockMvc.perform(get("/api/employee/applications")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("ACCEPTED"))
            .andExpect(jsonPath("$[0].jobTitle").value("Lifecycle workflow task"));
    }

    @Test
    void deletedPostingSnapshotRetainsAfterArrivalCompensationAndReviewEligibility() throws Exception {
        AcceptedApplication accepted = createAcceptedApplication("560.05");

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/arrival",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk());

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/cancel-after-arrival",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED_AFTER_ARRIVAL"))
            .andExpect(jsonPath("$.cancellationCompensationAmount").value(168.02));

        mockMvc.perform(patch("/api/employer/jobs/{jobId}", accepted.jobId())
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ARCHIVED\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/employer/jobs/{jobId}", accepted.jobId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employee/applications")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("CANCELLED_AFTER_ARRIVAL"))
            .andExpect(jsonPath("$[0].agreedPayAmount").value(560.05))
            .andExpect(jsonPath("$[0].cancellationCompensationAmount").value(168.02))
            .andExpect(jsonPath("$[0].jobPostingStatus").value("ARCHIVED"));

        mockMvc.perform(post("/api/employee/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":5,\"comment\":\"Fair communication.\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employeeReviewRating").value(5));

        mockMvc.perform(get("/api/employer/applicants")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].digitalRecord").value(true))
            .andExpect(jsonPath("$[0].applicants[0].status").value("CANCELLED_AFTER_ARRIVAL"))
            .andExpect(jsonPath("$[0].applicants[0].cancellationCompensationAmount").value(168.02))
            .andExpect(jsonPath("$[0].applicants[0].employeeReviewRating").value(5));
    }

    @Test
    void employerAndEmployeeRecordsRetainWithdrawnApplicationAndTimestamp() throws Exception {
        String jobResponse = mockMvc.perform(post("/api/employer/jobs")
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Withdrawn application record",
                      "location": "Batangas City",
                      "payAmount": 560,
                      "currency": "PHP",
                      "payPeriod": "DAILY",
                      "workType": "Daily",
                      "classification": "Construction & Trades",
                      "description": "A pending application that is withdrawn."
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        long jobId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(jobResponse).get("id").asLong();

        mockMvc.perform(post("/api/employee/applications/{jobId}", jobId)
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"coverNote\":\"Available this week\"}"))
            .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/employee/applications/{jobId}", jobId)
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employee/applications")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("CANCELLED"))
            .andExpect(jsonPath("$[0].cancelledAt").isNotEmpty())
            .andExpect(jsonPath("$[0].jobTitle").value("Withdrawn application record"));

        mockMvc.perform(get("/api/employer/applicants")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].applicants[0].status").value("CANCELLED"))
            .andExpect(jsonPath("$[0].applicants[0].cancelledAt").isNotEmpty())
            .andExpect(jsonPath("$[0].applicants[0].queuePosition").value(0));
    }

    @Test
    void wageCheckReturnsTheMatchedReferenceAndDisclaimer() throws Exception {
        mockMvc.perform(post("/api/employer/wage-check")
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "location": "Batangas City",
                      "classification": "Construction & Trades",
                      "payAmount": 560,
                      "currency": "PHP",
                      "payPeriod": "DAILY"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.eligible").value(true))
            .andExpect(jsonPath("$.minimumAmount").value(560.00))
            .andExpect(jsonPath("$.guidelineVersion").value(1))
            .andExpect(jsonPath("$.sourceLabel").value("EquiWork demo guideline"))
            .andExpect(jsonPath("$.disclaimer").value(containsString("not official wage determinations")));
    }

    @Test
    void wageCheckReportsMissingGuidelineAndPublishRejectsIt() throws Exception {
        String request = """
            {
              "location": "Batangas City",
              "classification": "Unlisted Classification",
              "payAmount": 560,
              "currency": "PHP",
              "payPeriod": "DAILY"
            }
            """;

        mockMvc.perform(post("/api/employer/wage-check")
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.eligible").value(false))
            .andExpect(jsonPath("$.minimumAmount").doesNotExist())
            .andExpect(jsonPath("$.guidelineVersion").doesNotExist())
            .andExpect(jsonPath("$.sourceLabel").doesNotExist())
            .andExpect(jsonPath("$.message").value(containsString("No wage guideline is configured")));

        mockMvc.perform(post("/api/employer/jobs")
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Unmatched classification job",
                      "location": "Batangas City",
                      "payAmount": 560,
                      "currency": "PHP",
                      "payPeriod": "DAILY",
                      "workType": "Daily",
                      "classification": "Unlisted Classification",
                      "description": "This job has no configured guideline."
                    }
                    """))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.message").value(containsString("No wage guideline is configured")))
            .andExpect(jsonPath("$.message").value(containsString("not official wage determinations")));
    }

    @Test
    void arrivalCancellationPaysThirtyPercentAndEmployeeCanReviewEmployer() throws Exception {
        AcceptedApplication accepted = createAcceptedApplication("560.05");

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/arrival",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
            .andExpect(jsonPath("$.arrivedAt").isNotEmpty());

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/cancel-after-arrival",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED_AFTER_ARRIVAL"))
            .andExpect(jsonPath("$.cancelledAfterArrivalAt").isNotEmpty())
            .andExpect(jsonPath("$.cancellationCompensationAmount").value(168.02));

        mockMvc.perform(post("/api/employee/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":5,\"comment\":\"Fair communication.\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employeeReviewRating").value(5))
            .andExpect(jsonPath("$.employeeReviewComment").value("Fair communication."))
            .andExpect(jsonPath("$.employeeReviewedAt").isNotEmpty());

        String employeeApplications = mockMvc.perform(get("/api/employee/applications")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
        JsonNode employeeApplication = findApplication(employeeApplications, accepted.applicationId());
        assertEquals(accepted.applicationId(), employeeApplication.get("id").asLong());
        assertFalse(employeeApplication.get("arrivedAt").isNull());
        assertEquals(0, employeeApplication.get("cancellationCompensationAmount")
            .decimalValue().compareTo(new BigDecimal("168.02")));
        assertEquals(5, employeeApplication.get("employeeReviewRating").asInt());

        mockMvc.perform(post("/api/employee/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":4,\"comment\":\"Duplicate.\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void noShowAllowsEmployerReviewAndPreventsInvalidTransition() throws Exception {
        AcceptedApplication accepted = createAcceptedApplication();

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/no-show",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("NO_SHOW"))
            .andExpect(jsonPath("$.noShowAt").isNotEmpty());

        mockMvc.perform(post("/api/employer/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":1,\"comment\":\"Did not arrive.\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employerReviewRating").value(1))
            .andExpect(jsonPath("$.employerReviewComment").value("Did not arrive."))
            .andExpect(jsonPath("$.employerReviewedAt").isNotEmpty());

        mockMvc.perform(post("/api/employer/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":2}"))
            .andExpect(status().isConflict());
    }

    @Test
    void lifecycleRejectsCancellationBeforeArrivalReviewBeforeEligibleStateAndInvalidRating() throws Exception {
        AcceptedApplication accepted = createAcceptedApplication();

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/cancel-after-arrival",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/employee/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":5}"))
            .andExpect(status().isConflict());

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/arrival",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk());

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/no-show",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/employer/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":6}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void completedApplicationSupportsReviewsFromBothDirections() throws Exception {
        AcceptedApplication accepted = createAcceptedApplication();

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/arrival",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk());

        mockMvc.perform(post(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}/complete",
                accepted.jobId(), accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(post("/api/employee/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":4}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employeeReviewRating").value(4));

        mockMvc.perform(post("/api/employer/applications/{applicationId}/review", accepted.applicationId())
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":5}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employerReviewRating").value(5));
    }

    @Test
    void publishRejectsCompensationBelowTheMatchedGuideline() throws Exception {
        mockMvc.perform(post("/api/employer/jobs")
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Below minimum job",
                      "location": "Batangas City",
                      "payAmount": 559.99,
                      "currency": "PHP",
                      "payPeriod": "DAILY",
                      "workType": "Daily",
                      "classification": "Construction & Trades",
                      "description": "This job is just below the configured guideline."
                    }
                    """))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.message").value(containsString("below the configured sample minimum of 560.00")))
            .andExpect(jsonPath("$.message").value(containsString("not official wage determinations")));
    }

    private AcceptedApplication createAcceptedApplication() throws Exception {
        return createAcceptedApplication("560");
    }

    private AcceptedApplication createAcceptedApplication(String payAmount) throws Exception {
        String jobResponse = mockMvc.perform(post("/api/employer/jobs")
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Lifecycle workflow task",
                      "location": "Batangas City",
                      "payAmount": %s,
                      "currency": "PHP",
                      "payPeriod": "DAILY",
                      "workType": "Daily",
                      "classification": "Construction & Trades",
                      "description": "A task for lifecycle integration testing."
                    }
                    """.formatted(payAmount)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        long jobId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(jobResponse).get("id").asLong();

        String applicationResponse = mockMvc.perform(post("/api/jobs/{jobId}/applications", jobId)
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"experience\":\"Experienced\",\"note\":\"Available.\"}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        long applicationId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(applicationResponse).get("id").asLong();

        mockMvc.perform(patch(
                "/api/employer/jobs/{jobId}/applicants/{applicationId}", jobId, applicationId)
                .header("Authorization", "Bearer " + employerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ACCEPTED\"}"))
            .andExpect(status().isOk());
        return new AcceptedApplication(jobId, applicationId);
    }

    private record AcceptedApplication(long jobId, long applicationId) {
    }

    private JsonNode findApplication(String response, long applicationId) throws Exception {
        JsonNode applications = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(response);
        for (JsonNode application : applications) {
            if (application.get("id").asLong() == applicationId) {
                return application;
            }
        }
        throw new AssertionError("Application was not present in the employee applications response.");
    }
}
