package com.campusfix.dashboard.dto;

import com.campusfix.complaint.ComplaintStatus;
import com.campusfix.complaint.Priority;
import com.campusfix.complaint.dto.ComplaintListItem;

import java.util.List;
import java.util.Map;

/** Every status and priority key is always present (0 if none). */
public record DashboardSummary(
        long total,
        Map<ComplaintStatus, Long> byStatus,
        Map<Priority, Long> byPriority,
        List<ComplaintListItem> recent
) {}
