package com.equiowork.backend.dto;

public class LoginResponse {
    private String message;
    private Long userId;
    private String email;
    private String role;
    private String firstName;
    private String lastName;
    private String name;
    private Long companyId;
    private String companyName;
    private String token;

    public LoginResponse(String message, Long userId, String email, String role, String firstName, String lastName,
            Long companyId, String companyName, String token) {
        this.message = message;
        this.userId = userId;
        this.email = email;
        this.role = role;
        this.firstName = firstName;
        this.lastName = lastName;
        this.name = fullName(firstName, lastName);
        this.companyId = companyId;
        this.companyName = companyName;
        this.token = token;
    }

    private static String fullName(String firstName, String lastName) {
        return java.util.stream.Stream.of(firstName, lastName)
            .filter(part -> part != null && !part.isBlank())
            .collect(java.util.stream.Collectors.joining(" "));
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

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

    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
}
