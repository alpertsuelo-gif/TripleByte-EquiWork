package com.equiowork.backend.employerlanding.dto;

import com.equiowork.backend.dto.ProfileReviewSummary;

public record EmployerProfileResponse(
    Long userId,
    Long companyId,
    String email,
    String role,
    String firstName,
    String lastName,
    String name,
    String roleTitle,
    String companyName,
    String country,
    String areaCode,
    String phoneNumber,
    String fullPhoneNumber,
    String industry,
    String companyLocation,
    String teamSize,
    String website,
    String bio,
    String timezone,
    boolean publicVisibility,
    ProfileReviewSummary reviewSummary,
    String token
) {
}
