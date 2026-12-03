package com.campusfix.complaint.dto;

import com.campusfix.complaint.ComplaintStatus;
import com.campusfix.complaint.Priority;

import java.util.List;

/** Optional list filters, bound from query params: ?status=OPEN&status=ASSIGNED&priority=HIGH&q=ac */
public record ComplaintFilter(
        List<ComplaintStatus> status,
        Priority priority,
        Long categoryId,
        Long departmentId,
        Long assignedToId,
        String q
) {}
