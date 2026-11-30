package com.equiowork.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.JobPosting;
import com.equiowork.backend.repository.AccountRepository;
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
            .andExpect(jsonPath("$.skills[0]").value("Gardening"))
            .andExpect(jsonPath("$.available").value(false));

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
            .andExpect(jsonPath("$[0].status").value("CANCELLED"));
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
