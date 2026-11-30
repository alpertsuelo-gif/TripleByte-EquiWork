package com.equiowork.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public class JobPostingRequest {

    @NotBlank
    @Size(max = 160)
    private String title;

    @NotBlank
    @Size(max = 4000)
    private String description;

    @NotBlank
    @Size(max = 100)
    private String category;

    @NotBlank
    @Size(max = 160)
    private String location;

    @NotBlank
    @Size(max = 60)
    private String employmentType;

    @PositiveOrZero
    private double rateAmount;

    @NotBlank
    @Size(max = 30)
    private String rateUnit;

    @Size(max = 160)
    private String startSchedule;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getEmploymentType() { return employmentType; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
    public double getRateAmount() { return rateAmount; }
    public void setRateAmount(double rateAmount) { this.rateAmount = rateAmount; }
    public String getRateUnit() { return rateUnit; }
    public void setRateUnit(String rateUnit) { this.rateUnit = rateUnit; }
    public String getStartSchedule() { return startSchedule; }
    public void setStartSchedule(String startSchedule) { this.startSchedule = startSchedule; }
}
