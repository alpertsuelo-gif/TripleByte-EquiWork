package com.equiowork.backend.employerlanding.security;

public record EmployerPrincipal(Long accountId, String email, String role) {
}
