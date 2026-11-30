package com.equiowork.backend.dto;

import jakarta.validation.constraints.Size;

public class ApplyForJobRequest {

    @Size(max = 2000)
    private String coverNote;

    public String getCoverNote() { return coverNote; }
    public void setCoverNote(String coverNote) { this.coverNote = coverNote; }
}
