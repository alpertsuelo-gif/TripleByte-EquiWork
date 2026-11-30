package com.equiowork.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.JoinColumn;

@Entity
public class EmployeeSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false, unique = true)
    private Employee employee;

    private boolean jobAlertsEnabled = true;
    private boolean autoQueueMatches = true;
    private String searchRadius = "Within 15 km (City-wide)";
    private String payoutMethod = "GCash / E-Wallet";
    private String payoutAccount;
    private boolean hidePhoneUntilMatch = true;

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; }
    public void setEmployee(Employee employee) { this.employee = employee; }
    public boolean isJobAlertsEnabled() { return jobAlertsEnabled; }
    public void setJobAlertsEnabled(boolean jobAlertsEnabled) { this.jobAlertsEnabled = jobAlertsEnabled; }
    public boolean isAutoQueueMatches() { return autoQueueMatches; }
    public void setAutoQueueMatches(boolean autoQueueMatches) { this.autoQueueMatches = autoQueueMatches; }
    public String getSearchRadius() { return searchRadius; }
    public void setSearchRadius(String searchRadius) { this.searchRadius = searchRadius; }
    public String getPayoutMethod() { return payoutMethod; }
    public void setPayoutMethod(String payoutMethod) { this.payoutMethod = payoutMethod; }
    public String getPayoutAccount() { return payoutAccount; }
    public void setPayoutAccount(String payoutAccount) { this.payoutAccount = payoutAccount; }
    public boolean isHidePhoneUntilMatch() { return hidePhoneUntilMatch; }
    public void setHidePhoneUntilMatch(boolean hidePhoneUntilMatch) { this.hidePhoneUntilMatch = hidePhoneUntilMatch; }
}
