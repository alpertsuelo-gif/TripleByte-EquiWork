package com.equiowork.backend.dto;

public class CompanySetupResponse {
    private String token;
    private Long userId;
    private Long companyId;

    public CompanySetupResponse(String token, Long userId, Long companyId) {
        this.token = token;
        this.userId = userId;
        this.companyId = companyId;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }
}