package com.equiowork.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.equiowork.backend.model.JobPosting;

import jakarta.persistence.LockModeType;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {
    List<JobPosting> findByOpenTrueOrderByCreatedAtDesc();
    List<JobPosting> findAllByEmployer_IdOrderByPostedAtDesc(Long employerId);
    Optional<JobPosting> findByIdAndEmployer_Id(Long jobId, Long employerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from JobPosting job where job.id = :jobId and job.employer.id = :employerId")
    Optional<JobPosting> findForUpdateByIdAndEmployerId(
        @Param("jobId") Long jobId,
        @Param("employerId") Long employerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from JobPosting job where job.id = :jobId")
    Optional<JobPosting> findForUpdateById(@Param("jobId") Long jobId);
}
