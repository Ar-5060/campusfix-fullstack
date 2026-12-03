package com.campusfix.complaint.dto;

import com.campusfix.category.dto.CategorySummary;
import com.campusfix.complaint.ComplaintAction;
import com.campusfix.complaint.ComplaintStatus;
import com.campusfix.complaint.Priority;
import com.campusfix.department.dto.DepartmentResponse;
import com.campusfix.user.dto.UserSummary;

import java.time.Instant;
import java.util.List;

/** Full complaint, for the detail page. allowedActions depends on WHO is asking. */
public record ComplaintResponse(
        Long id,
        String ticketNo,
        String title,
        String description,
        String location,
        Priority priority,
        ComplaintStatus status,
        CategorySummary category,
        DepartmentResponse department,
        UserSummary createdBy,
        UserSummary assignedTo,
        String resolutionNote,
        Instant resolvedAt,
        Instant createdAt,
        Instant updatedAt,
        List<ComplaintAction> allowedActions
) {}
