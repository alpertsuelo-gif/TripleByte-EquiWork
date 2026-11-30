package com.equiowork.backend.employerlanding.dto;

import com.equiowork.backend.employerlanding.model.ApplicationStatus;

import jakarta.validation.constraints.NotNull;

public record ApplicantStatusRequest(@NotNull ApplicationStatus status) {
}
