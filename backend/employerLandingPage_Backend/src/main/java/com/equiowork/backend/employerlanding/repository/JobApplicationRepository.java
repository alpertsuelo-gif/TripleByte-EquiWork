package com.equiowork.backend.employerlanding.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equiowork.backend.employerlanding.model.JobApplication;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    List<JobApplication> findByJobPosting_IdOrderByAppliedAtAscIdAsc(Long jobId);

    List<JobApplication> findByJobPosting_Company_Owner_IdOrderByAppliedAtAscIdAsc(Long employerId);

    Optional<JobApplication> findByIdAndJobPosting_Id(Long applicationId, Long jobId);

    boolean existsByJobPosting_IdAndEmployee_Id(Long jobId, Long employeeId);

    long countByJobPosting_Id(Long jobId);
}
