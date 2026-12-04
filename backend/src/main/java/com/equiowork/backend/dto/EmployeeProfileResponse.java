package com.equiowork.backend.dto;

import java.util.List;

import com.equiowork.backend.model.Employee;

public class EmployeeProfileResponse {

    private final Long id;
    private final String email;
    private final String firstName;
    private final String lastName;
    private final String name;
    private final String mobileNumber;
    private final String profileLocation;
    private final String expectedSalary;
    private final String bio;
    private final List<String> skills;
    private final boolean available;
    private final long completedJobsCount;
    private final ProfileReviewSummary reviewSummary;

    public EmployeeProfileResponse(
        Employee employee,
        long completedJobsCount,
        ProfileReviewSummary reviewSummary
    ) {
        this.id = employee.getId();
        this.email = employee.getEmail();
        this.firstName = employee.getFirstName();
        this.lastName = employee.getLastName();
        this.name = String.join(
            " ",
            employee.getFirstName() == null ? "" : employee.getFirstName(),
            employee.getLastName() == null ? "" : employee.getLastName()
        ).trim();
        this.mobileNumber = employee.getMobileNumber();
        this.profileLocation = employee.getProfileLocation();
        this.expectedSalary = employee.getExpectedSalary();
        this.bio = employee.getBio();
        this.skills = employee.getSkills() == null ? List.of() : List.copyOf(employee.getSkills());
        this.available = employee.isAvailable();
        this.completedJobsCount = completedJobsCount;
        this.reviewSummary = reviewSummary;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getName() { return name; }
    public String getMobileNumber() { return mobileNumber; }
    public String getProfileLocation() { return profileLocation; }
    public String getExpectedSalary() { return expectedSalary; }
    public String getBio() { return bio; }
    public List<String> getSkills() { return skills; }
    public boolean isAvailable() { return available; }
    public long getCompletedJobsCount() { return completedJobsCount; }
    public ProfileReviewSummary getReviewSummary() { return reviewSummary; }
}
