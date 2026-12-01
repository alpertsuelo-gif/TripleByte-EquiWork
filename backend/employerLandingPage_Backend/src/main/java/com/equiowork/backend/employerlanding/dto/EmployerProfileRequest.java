package com.equiowork.backend.employerlanding.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmployerProfileRequest(
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(max = 80) String firstName,
    @NotBlank @Size(max = 80) String lastName,
    @Size(max = 120) String roleTitle,
    @NotBlank @Size(max = 120) String companyName,
    @Size(max = 80) String country,
    @Size(max = 20) String areaCode,
    @Size(max = 40) String phoneNumber,
    @Size(max = 120) String industry,
    @Size(max = 180) String companyLocation,
    @Size(max = 40) String teamSize,
    @Size(max = 255) String website,
    @Size(max = 1200) String bio,
    @Size(max = 80) String timezone,
    boolean publicVisibility
) {
}
