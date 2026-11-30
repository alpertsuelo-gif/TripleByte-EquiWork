package com.equiowork.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equiowork.backend.model.JobPosting;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {
    List<JobPosting> findByOpenTrueOrderByCreatedAtDesc();
}
