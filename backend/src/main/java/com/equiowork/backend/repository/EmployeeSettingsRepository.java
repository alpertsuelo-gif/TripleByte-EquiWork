package com.equiowork.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.EmployeeSettings;

public interface EmployeeSettingsRepository extends JpaRepository<EmployeeSettings, Long> {
    Optional<EmployeeSettings> findByEmployee(Employee employee);
}
