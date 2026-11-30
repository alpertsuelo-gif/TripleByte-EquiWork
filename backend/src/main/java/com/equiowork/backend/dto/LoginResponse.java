package com.equiowork.backend.dto;

public class LoginResponse {
    private String message;
    private String email;
    private String role;
    private String token;
    private Long userId;

    public LoginResponse(String message, String email, String role, String token, Long userId) {
        this.message = message;
        this.email = email;
        this.role = role;
        this.token = token;
        this.userId = userId;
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
}
