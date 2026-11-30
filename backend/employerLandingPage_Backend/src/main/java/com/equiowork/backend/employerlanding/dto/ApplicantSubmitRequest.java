package com.equiowork.backend.employerlanding.dto;

import jakarta.validation.constraints.Size;

public record ApplicantSubmitRequest(
    @Size(max = 120) String experience,
    @Size(max = 1200) String note
) {
}
