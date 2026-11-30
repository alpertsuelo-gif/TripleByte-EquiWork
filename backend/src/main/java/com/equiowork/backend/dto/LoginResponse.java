package com.equiowork.backend.dto;

public class LoginResponse {
    private String message;
    private Long userId;
    private String email;
    private String role;
    private String token;

    public LoginResponse(String message, Long userId, String email, String role, String token) {
        this.message = message;
        this.userId = userId;
        this.email = email;
        this.role = role;
        this.token = token;
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
}
