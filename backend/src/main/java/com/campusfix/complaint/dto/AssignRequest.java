package com.campusfix.complaint.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AssignRequest(

        @NotNull(message = "Staff is required")
        Long staffId,

        @Size(max = 1000, message = "Note must be at most 1000 characters")
        String note
) {}
