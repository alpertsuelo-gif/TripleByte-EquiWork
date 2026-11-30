package com.equiowork.backend.employerlanding.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.equiowork.backend.employerlanding.model.JobPosting;

import jakarta.persistence.LockModeType;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {
    List<JobPosting> findAllByCompany_Owner_IdOrderByPostedAtDesc(Long employerId);

    Optional<JobPosting> findByIdAndCompany_Owner_Id(Long jobId, Long employerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from JobPosting job join job.company company where job.id = :jobId and company.owner.id = :employerId")
    Optional<JobPosting> findForUpdateByIdAndEmployerId(
        @Param("jobId") Long jobId,
        @Param("employerId") Long employerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from JobPosting job where job.id = :jobId")
    Optional<JobPosting> findForUpdateById(@Param("jobId") Long jobId);
}
