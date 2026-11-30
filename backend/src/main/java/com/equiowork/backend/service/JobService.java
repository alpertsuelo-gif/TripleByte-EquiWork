package com.equiowork.backend.service;

import java.util.List;

import com.equiowork.backend.dto.ApplyForJobRequest;
import com.equiowork.backend.dto.JobApplicationResponse;
import com.equiowork.backend.dto.JobPostingRequest;
import com.equiowork.backend.dto.JobResponse;

public interface JobService {
    List<JobResponse> searchJobs(String keyword, String location, String category, String employmentType, Double minPay);
    JobResponse createJob(String email, JobPostingRequest request);
    List<JobResponse> getSavedJobs(String email);
    void saveJob(String email, Long jobId);
    void removeSavedJob(String email, Long jobId);
    List<JobApplicationResponse> getApplications(String email);
    JobApplicationResponse apply(String email, Long jobId, ApplyForJobRequest request);
    void cancelApplication(String email, Long jobId);
}
