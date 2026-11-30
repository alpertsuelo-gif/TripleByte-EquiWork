package com.equiowork.backend.dto;

import com.equiowork.backend.model.EmployeeSettings;

public class EmployeeSettingsResponse {

    private final boolean jobAlertsEnabled;
    private final boolean autoQueueMatches;
    private final String searchRadius;
    private final String payoutMethod;
    private final String payoutAccount;
    private final boolean hidePhoneUntilMatch;

    public EmployeeSettingsResponse(EmployeeSettings settings) {
        this.jobAlertsEnabled = settings.isJobAlertsEnabled();
        this.autoQueueMatches = settings.isAutoQueueMatches();
        this.searchRadius = settings.getSearchRadius();
        this.payoutMethod = settings.getPayoutMethod();
        this.payoutAccount = settings.getPayoutAccount();
        this.hidePhoneUntilMatch = settings.isHidePhoneUntilMatch();
    }

    public boolean isJobAlertsEnabled() { return jobAlertsEnabled; }
    public boolean isAutoQueueMatches() { return autoQueueMatches; }
    public String getSearchRadius() { return searchRadius; }
    public String getPayoutMethod() { return payoutMethod; }
    public String getPayoutAccount() { return payoutAccount; }
    public boolean isHidePhoneUntilMatch() { return hidePhoneUntilMatch; }
}
