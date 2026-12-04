package com.equiowork.backend.dto;

public class LoginResponse {
    private String message;
    private String email;
    private String role;
    private String token;
    private Long userId;
    private String firstName;
    private String lastName;
    private String name;

    public LoginResponse(
        String message,
        String email,
        String role,
        String token,
        Long userId,
        String firstName,
        String lastName
    ) {
        this.message = message;
        this.email = email;
        this.role = role;
        this.token = token;
        this.userId = userId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.name = String.join(" ", firstName == null ? "" : firstName, lastName == null ? "" : lastName).trim();
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
