package com.equiowork.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.JobApplication;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    List<JobApplication> findByEmployeeOrderByAppliedAtDesc(Employee employee);
    Optional<JobApplication> findByEmployeeAndJobId(Employee employee, Long jobId);
}
