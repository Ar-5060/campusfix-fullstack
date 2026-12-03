package com.campusfix.complaint.dto;

import com.campusfix.complaint.ComplaintStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** note is required for RESOLVED, REJECTED and reopen (checked in the service). */
public record StatusChangeRequest(

        @NotNull(message = "Status is required")
        ComplaintStatus status,

        @Size(max = 1000, message = "Note must be at most 1000 characters")
        String note
) {}
