package com.equiowork.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.JobApplication;

import jakarta.persistence.LockModeType;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    List<JobApplication> findByEmployeeOrderByAppliedAtAscIdAsc(Employee employee);
    long countByEmployee_IdAndStatus(Long employeeId, JobApplication.Status status);
    List<JobApplication> findByEmployee_IdAndEmployerReviewRatingIsNotNullOrderByEmployerReviewedAtDescIdDesc(
        Long employeeId
    );
    List<JobApplication> findByJob_Employer_IdAndEmployeeReviewRatingIsNotNullOrderByEmployeeReviewedAtDescIdDesc(
        Long employerId
    );
    Optional<JobApplication> findByEmployeeAndJobId(Employee employee, Long jobId);
    List<JobApplication> findByJob_IdOrderByAppliedAtAscIdAsc(Long jobId);
    List<JobApplication> findByJob_Employer_IdOrderByAppliedAtAscIdAsc(Long employerId);
    List<JobApplication> findByDigitalRecord_IdOrderByAppliedAtAscIdAsc(Long digitalRecordId);
    Optional<JobApplication> findByIdAndJob_Id(Long applicationId, Long jobId);
    boolean existsByJob_IdAndEmployee_Id(Long jobId, Long employeeId);
    long countByJob_Id(Long jobId);
    long countByJob_IdAndStatusNot(Long jobId, JobApplication.Status status);
    long countByJob_IdAndStatusNotIn(Long jobId, List<JobApplication.Status> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from JobApplication application where application.id = :applicationId")
    Optional<JobApplication> findForUpdateById(@Param("applicationId") Long applicationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select application from JobApplication application
        where application.id = :applicationId and application.job.id = :jobId
        """)
    Optional<JobApplication> findForUpdateByIdAndJobId(
        @Param("applicationId") Long applicationId,
        @Param("jobId") Long jobId
    );

    @Query("""
        select application from JobApplication application
        left join application.job liveJob
        left join application.digitalRecord digitalRecord
        where application.employeeReviewRating is not null
          and (liveJob.employer.id = :employerId or digitalRecord.employer.id = :employerId)
        order by application.employeeReviewedAt desc, application.id desc
        """)
    List<JobApplication> findEmployeeReviewsForEmployer(@Param("employerId") Long employerId);
}
