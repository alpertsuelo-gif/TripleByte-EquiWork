package com.equiowork.backend.employerlanding.dto;

import com.equiowork.backend.employerlanding.model.JobStatus;

import jakarta.validation.constraints.NotNull;

public record JobStatusUpdateRequest(@NotNull JobStatus status) {
}
