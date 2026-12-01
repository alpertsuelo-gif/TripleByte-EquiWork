package com.equiowork.backend.employerlanding.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.equiowork.backend.employerlanding.dto.EmployerProfileRequest;
import com.equiowork.backend.employerlanding.dto.EmployerProfileResponse;
import com.equiowork.backend.employerlanding.security.EmployerPrincipal;
import com.equiowork.backend.employerlanding.service.EmployerProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/employer/profile")
public class EmployerProfileController {

    private final EmployerProfileService profileService;

    public EmployerProfileController(EmployerProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public EmployerProfileResponse getProfile(@AuthenticationPrincipal EmployerPrincipal employer) {
        return profileService.getProfile(employer.accountId());
    }

    @PutMapping
    public EmployerProfileResponse updateProfile(
        @AuthenticationPrincipal EmployerPrincipal employer,
        @Valid @RequestBody EmployerProfileRequest request
    ) {
        return profileService.updateProfile(employer.accountId(), request);
    }
}
