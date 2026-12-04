package com.equiowork.backend.employerlanding;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.CompanyRepository;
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

    private String employerToken;
    private String employeeToken;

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

        Employee employee = new Employee();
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
            .andReturn()
            .getResponse()
            .getContentAsString();
        long jobId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(jobResponse).get("id").asLong();

        mockMvc.perform(get("/api/jobs")
                .param("keyword", "Unified workflow task")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(jobId))
            .andExpect(jsonPath("$[0].rateAmount").value(560.0))
            .andExpect(jsonPath("$[0].companyName").value("Unified Workflow Company"));

        mockMvc.perform(post("/api/employee/applications/{jobId}", jobId)
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"coverNote\":\"Available this week\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("APPLIED"));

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
            .andExpect(jsonPath("$.queuePosition").value(2));

        mockMvc.perform(get("/api/employer/applicants")
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].applicants[0].name").value("Alex Worker"));

        String applicantsResponse = mockMvc.perform(get("/api/employer/jobs/{jobId}/applicants", jobId)
                .header("Authorization", "Bearer " + employerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.applicants[0].name").value("Alex Worker"))
            .andExpect(jsonPath("$.applicants[0].status").value("PENDING"))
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
            .andExpect(jsonPath("$[0].status").value("ACCEPTED"));
    }
}
