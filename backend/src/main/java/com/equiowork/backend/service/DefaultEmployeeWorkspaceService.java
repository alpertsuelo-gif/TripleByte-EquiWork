package com.equiowork.backend.service;

import java.util.ArrayList;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.equiowork.backend.dto.EmployeeProfileRequest;
import com.equiowork.backend.dto.EmployeeProfileResponse;
import com.equiowork.backend.dto.EmployeeSettingsRequest;
import com.equiowork.backend.dto.EmployeeSettingsResponse;
import com.equiowork.backend.model.Account;
import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.EmployeeSettings;
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.EmployeeSettingsRepository;

@Service
public class DefaultEmployeeWorkspaceService implements EmployeeWorkspaceService {

    private final AccountRepository accountRepository;
    private final EmployeeSettingsRepository settingsRepository;

    public DefaultEmployeeWorkspaceService(
        AccountRepository accountRepository,
        EmployeeSettingsRepository settingsRepository
    ) {
        this.accountRepository = accountRepository;
        this.settingsRepository = settingsRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeProfileResponse getProfile(String email) {
        return new EmployeeProfileResponse(findEmployee(email));
    }

    @Override
    @Transactional
    public EmployeeProfileResponse updateProfile(String email, EmployeeProfileRequest request) {
        Employee employee = findEmployee(email);
        employee.setFirstName(request.getFirstName().trim());
        employee.setLastName(request.getLastName().trim());
        employee.setMobileNumber(clean(request.getMobileNumber()));
        employee.setProfileLocation(clean(request.getProfileLocation()));
        employee.setExpectedSalary(clean(request.getExpectedSalary()));
        employee.setBio(clean(request.getBio()));
        employee.setSkills(request.getSkills() == null
            ? new ArrayList<>()
            : new ArrayList<>(request.getSkills().stream()
                .map(String::trim).filter(value -> !value.isEmpty()).distinct().toList()));
        employee.setAvailable(request.isAvailable());
        return new EmployeeProfileResponse(accountRepository.save(employee));
    }

    @Override
    @Transactional
    public EmployeeSettingsResponse getSettings(String email) {
        Employee employee = findEmployee(email);
        return new EmployeeSettingsResponse(settingsRepository.findByEmployee(employee)
            .orElseGet(() -> createDefaultSettings(employee)));
    }

    @Override
    @Transactional
    public EmployeeSettingsResponse updateSettings(String email, EmployeeSettingsRequest request) {
        Employee employee = findEmployee(email);
        EmployeeSettings settings = settingsRepository.findByEmployee(employee)
            .orElseGet(() -> createDefaultSettings(employee));
        settings.setJobAlertsEnabled(request.isJobAlertsEnabled());
        settings.setAutoQueueMatches(request.isAutoQueueMatches());
        settings.setSearchRadius(clean(request.getSearchRadius()));
        settings.setPayoutMethod(clean(request.getPayoutMethod()));
        settings.setPayoutAccount(clean(request.getPayoutAccount()));
        settings.setHidePhoneUntilMatch(request.isHidePhoneUntilMatch());
        return new EmployeeSettingsResponse(settingsRepository.save(settings));
    }

    private EmployeeSettings createDefaultSettings(Employee employee) {
        EmployeeSettings settings = new EmployeeSettings();
        settings.setEmployee(employee);
        return settingsRepository.save(settings);
    }

    private Employee findEmployee(String email) {
        Account account = accountRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists."));
        if (account instanceof Employee employee) {
            return employee;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employee account required.");
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
