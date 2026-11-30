package com.equiowork.backend.controller;

import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.equiowork.backend.dto.EmployeeProfileRequest;
import com.equiowork.backend.dto.EmployeeProfileResponse;
import com.equiowork.backend.dto.EmployeeSettingsRequest;
import com.equiowork.backend.dto.EmployeeSettingsResponse;
import com.equiowork.backend.service.EmployeeWorkspaceService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/employee")
public class EmployeeWorkspaceController {

    private final EmployeeWorkspaceService employeeWorkspaceService;

    public EmployeeWorkspaceController(EmployeeWorkspaceService employeeWorkspaceService) {
        this.employeeWorkspaceService = employeeWorkspaceService;
    }

    @GetMapping("/profile")
    public EmployeeProfileResponse getProfile(Authentication authentication) {
        return employeeWorkspaceService.getProfile(authentication.getName());
    }

    @PutMapping("/profile")
    public EmployeeProfileResponse updateProfile(
        Authentication authentication,
        @Valid @RequestBody EmployeeProfileRequest request
    ) {
        return employeeWorkspaceService.updateProfile(authentication.getName(), request);
    }

    @GetMapping("/settings")
    public EmployeeSettingsResponse getSettings(Authentication authentication) {
        return employeeWorkspaceService.getSettings(authentication.getName());
    }

    @PutMapping("/settings")
    public EmployeeSettingsResponse updateSettings(
        Authentication authentication,
        @Valid @RequestBody EmployeeSettingsRequest request
    ) {
        return employeeWorkspaceService.updateSettings(authentication.getName(), request);
    }
}
