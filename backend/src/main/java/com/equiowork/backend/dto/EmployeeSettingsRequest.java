package com.equiowork.backend.dto;

import jakarta.validation.constraints.Size;

public class EmployeeSettingsRequest {

    private boolean jobAlertsEnabled;
    private boolean autoQueueMatches;

    @Size(max = 80)
    private String searchRadius;

    @Size(max = 80)
    private String payoutMethod;

    @Size(max = 40)
    private String payoutAccount;

    private boolean hidePhoneUntilMatch;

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
