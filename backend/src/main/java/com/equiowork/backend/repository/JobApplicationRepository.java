package com.equiowork.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.JobApplication;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    List<JobApplication> findByEmployeeOrderByAppliedAtAscIdAsc(Employee employee);
    Optional<JobApplication> findByEmployeeAndJobId(Employee employee, Long jobId);
    List<JobApplication> findByJob_IdOrderByAppliedAtAscIdAsc(Long jobId);
    List<JobApplication> findByJob_Employer_IdOrderByAppliedAtAscIdAsc(Long employerId);
    Optional<JobApplication> findByIdAndJob_Id(Long applicationId, Long jobId);
    boolean existsByJob_IdAndEmployee_Id(Long jobId, Long employeeId);
    long countByJob_Id(Long jobId);
    long countByJob_IdAndStatusNot(Long jobId, JobApplication.Status status);
}
