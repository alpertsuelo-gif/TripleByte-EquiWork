package com.equiowork.backend.employerlanding.dto;

import java.util.List;

public record JobApplicantsResponse(
    Long jobId,
    String jobTitle,
    String location,
    List<ApplicantResponse> applicants
) {
}
