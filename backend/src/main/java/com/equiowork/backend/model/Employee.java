package com.equiowork.backend.model;

import java.util.List;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;

@Entity
public class Employee extends Account {

    @ElementCollection
    private List<String> preferredRoles;

    @ElementCollection
    private List<String> preferredLocations;

    private String expectedSalary;
    private String salaryPeriod;

    private String profileLocation;
    private String profileVisibility;

    @ElementCollection
    private List<String> workRoles;

    private String resumeFileName;

    @Override
    public String getDashboardPath() {
        return "employeeDashboard.html";
    }

    @Override
    public String getRoleName() {
        return "EMPLOYEE";
    }

    public List<String> getPreferredRoles() { return preferredRoles; }
    public void setPreferredRoles(List<String> preferredRoles) { this.preferredRoles = preferredRoles; }

    public List<String> getPreferredLocations() { return preferredLocations; }
    public void setPreferredLocations(List<String> preferredLocations) { this.preferredLocations = preferredLocations; }

    public String getExpectedSalary() { return expectedSalary; }
    public void setExpectedSalary(String expectedSalary) { this.expectedSalary = expectedSalary; }

    public String getSalaryPeriod() { return salaryPeriod; }
    public void setSalaryPeriod(String salaryPeriod) { this.salaryPeriod = salaryPeriod; }

    public String getProfileLocation() { return profileLocation; }
    public void setProfileLocation(String profileLocation) { this.profileLocation = profileLocation; }

    public String getProfileVisibility() { return profileVisibility; }
    public void setProfileVisibility(String profileVisibility) { this.profileVisibility = profileVisibility; }

    public List<String> getWorkRoles() { return workRoles; }
    public void setWorkRoles(List<String> workRoles) { this.workRoles = workRoles; }

    public String getResumeFileName() { return resumeFileName; }
    public void setResumeFileName(String resumeFileName) { this.resumeFileName = resumeFileName; }
}