package com.equiowork.backend.service;

import com.equiowork.backend.dto.EmployeeProfileRequest;
import com.equiowork.backend.dto.EmployeeProfileResponse;
import com.equiowork.backend.dto.EmployeeSettingsRequest;
import com.equiowork.backend.dto.EmployeeSettingsResponse;

public interface EmployeeWorkspaceService {
    EmployeeProfileResponse getProfile(String email);
    EmployeeProfileResponse updateProfile(String email, EmployeeProfileRequest request);
    EmployeeSettingsResponse getSettings(String email);
    EmployeeSettingsResponse updateSettings(String email, EmployeeSettingsRequest request);
}
