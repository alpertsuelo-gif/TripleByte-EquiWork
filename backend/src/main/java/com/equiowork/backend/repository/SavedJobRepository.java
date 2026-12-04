package com.equiowork.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.SavedJob;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {
    List<SavedJob> findByEmployee(Employee employee);
    Optional<SavedJob> findByEmployeeAndJobId(Employee employee, Long jobId);
    void deleteByJob_Id(Long jobId);
}
