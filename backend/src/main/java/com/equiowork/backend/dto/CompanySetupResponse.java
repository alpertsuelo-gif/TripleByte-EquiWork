package com.equiowork.backend.dto;

public class CompanySetupResponse {
    private String token;
    private Long userId;
    private Long companyId;
    private String email;
    private String role;
    private String firstName;
    private String lastName;
    private String name;
    private String companyName;

    public CompanySetupResponse(String token, Long userId, Long companyId, String email, String role,
            String firstName, String lastName, String companyName) {
        this.token = token;
        this.userId = userId;
        this.companyId = companyId;
        this.email = email;
        this.role = role;
        this.firstName = firstName;
        this.lastName = lastName;
        this.name = java.util.stream.Stream.of(firstName, lastName)
            .filter(part -> part != null && !part.isBlank())
            .collect(java.util.stream.Collectors.joining(" "));
        this.companyName = companyName;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
}