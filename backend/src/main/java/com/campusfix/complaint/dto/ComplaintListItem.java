package com.campusfix.complaint.dto;

import com.campusfix.complaint.ComplaintStatus;
import com.campusfix.complaint.Priority;

import java.time.Instant;

/** Lighter row for tables. */
public record ComplaintListItem(
        Long id,
        String ticketNo,
        String title,
        String location,
        Priority priority,
        ComplaintStatus status,
        String categoryName,
        String departmentCode,
        String createdByName,
        String assignedToName,
        Instant createdAt,
        Instant updatedAt
) {}
